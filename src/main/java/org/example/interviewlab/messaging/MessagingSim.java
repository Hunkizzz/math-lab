package org.example.interviewlab.messaging;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Teaching models for Kafka and RabbitMQ.
 *
 * <p>These are deliberately simplified simulators, not brokers: they model partitions, offsets,
 * consumer groups, rebalancing, exchanges, bindings, acks and dead-lettering. Delivery guarantees
 * are approximated; the UI states this limitation explicitly.</p>
 */
public final class MessagingSim {

    private MessagingSim() {
    }

    // ------------------------------------------------------------------ Kafka

    public static List<FailureScenario> failureScenarios() {
        return List.of(
                new FailureScenario(
                        "Consumer упал до обработки",
                        "Сообщение получено, обработка не началась, offset не закоммичен.",
                        List.of(
                                "1. consumer.poll() → сообщение offset=42",
                                "2. процесс убит (OOM / деплой / падение ноды)",
                                "3. rebalance: партиция достаётся другому consumer",
                                "4. новый consumer читает с committed offset (42 не закоммичен) → redelivery",
                                "5. обработчик должен быть идемпотентным: повторная доставка — норма"),
                        "At-least-once: сообщение не потеряно, но может быть доставлено повторно. "
                                + "Идемпотентность обязательна."),
                new FailureScenario(
                        "Падение после записи в БД, но до ACK",
                        "Обработка завершена, результат сохранён, подтверждение не отправлено.",
                        List.of(
                                "1. consumer обработал сообщение и записал заказ в БД",
                                "2. ACK/commit не отправлен — процесс упал",
                                "3. брокер считает сообщение неподтверждённым и доставит снова",
                                "4. повторная запись создаёт дубль заказа",
                                "5. решение: unique constraint на event_id или inbox-таблица дедупликации"),
                        "Это самый частый источник дублей в production. Без дедупликации "
                                + "exactly-once на уровне приложения не получится."),
                new FailureScenario(
                        "Offset закоммичен до обработки",
                        "Смещение сохранено раньше, чем выполнена работа.",
                        List.of(
                                "1. consumer.poll() → offset=42",
                                "2. commitSync() сразу после poll",
                                "3. обработка падает",
                                "4. новый consumer начинает с offset=43",
                                "5. сообщение 42 потеряно навсегда"),
                        "At-most-once: быстрее, но допускает потерю. Такой порядок недопустим "
                                + "для платёжных и заказных событий."),
                new FailureScenario(
                        "Временная недоступность БД",
                        "Обработчик не может записать результат, сообщение нужно вернуть.",
                        List.of(
                                "1. consumer получил сообщение",
                                "2. UPDATE упал: connection timeout",
                                "3. не коммитим offset, делаем retry с backoff",
                                "4. после N попыток — DLQ и алерт",
                                "5. повторная обработка после восстановления БД"),
                        "Retry должен быть ограничен и с backoff. Бесконечный retry блокирует "
                                + "партицию и увеличивает lag."),
                new FailureScenario(
                        "Нарушение порядка событий",
                        "Два события об одном заказе обработаны в обратном порядке.",
                        List.of(
                                "1. order.created и order.cancelled попали в разные партиции",
                                "2. consumer обработал cancelled раньше created",
                                "3. итоговое состояние заказа стало некорректным",
                                "4. исправление: один ключ заказа → одна партиция, либо версионирование событий"),
                        "Порядок гарантируется только внутри партиции. Ключ партиционирования — "
                                + "часть контракта домена."),
                new FailureScenario(
                        "Consumer lag растёт",
                        "Продюсер пишет быстрее, чем consumer успевает обрабатывать.",
                        List.of(
                                "1. lag = 1 200 000 сообщений и растёт",
                                "2. consumer-группа загружена на 100% CPU",
                                "3. добавление consumer'ов не помогает: партиций меньше",
                                "4. увеличение партиций + оптимизация обработки (batch, async I/O)",
                                "5. SLO на lag: алерт при превышении порога"),
                        "Параллелизм ограничен числом партиций. Масштабирование consumer'ов "
                                + "без увеличения партиций бесполезно."));
    }

    public enum ExchangeType {
        DIRECT, FANOUT, TOPIC
    }

    public record KafkaRecord(int partition, long offset, String key, String payload) {
        @Override
        public String toString() {
            return "p" + partition + "@" + offset + " [" + key + "] " + payload;
        }
    }

    // ------------------------------------------------------------------ RabbitMQ

    public record ConsumerState(String name, long[] positions, long[] committed, boolean alive) {
    }

    public static final class Kafka {

        private final int partitions;
        private final List<List<KafkaRecord>> logs = new ArrayList<>();
        private final long[] groupCommitted;
        private final Map<String, ConsumerState> consumers = new LinkedHashMap<>();
        private final Map<String, List<Integer>> assignment = new LinkedHashMap<>();
        private final List<String> log = new ArrayList<>();
        private long nextOffset = 0;

        public Kafka(int partitions, int consumerCount) {
            this.partitions = Math.max(1, Math.min(6, partitions));
            for (int i = 0; i < this.partitions; i++) {
                logs.add(new ArrayList<>());
            }
            this.groupCommitted = new long[this.partitions];
            for (int i = 0; i < Math.max(1, consumerCount); i++) {
                addConsumer("consumer-" + (i + 1));
            }
            rebalance();
        }

        public int partitions() {
            return partitions;
        }

        public List<List<KafkaRecord>> logs() {
            return logs.stream().map(List::copyOf).toList();
        }

        public long committed(int partition) {
            return groupCommitted[partition];
        }

        public Map<String, List<Integer>> assignment() {
            return Map.copyOf(assignment);
        }

        public List<ConsumerState> consumers() {
            return List.copyOf(consumers.values());
        }

        public List<String> log() {
            return List.copyOf(log);
        }

        public long totalMessages() {
            return logs.stream().mapToLong(List::size).sum();
        }

        public long lag() {
            long total = totalMessages();
            long committed = 0;
            for (long value : groupCommitted) {
                committed += value;
            }
            return Math.max(0, total - committed);
        }

        public void addConsumer(String name) {
            if (consumers.containsKey(name)) {
                return;
            }
            consumers.put(name, new ConsumerState(name, new long[partitions], new long[partitions], true));
            log.add("consumer " + name + " присоединился к группе");
        }

        public void removeConsumer(String name) {
            consumers.remove(name);
            assignment.values().forEach(list -> list.removeIf(value -> false));
            log.add("consumer " + name + " покинул группу");
            rebalance();
        }

        public void crash(String name) {
            ConsumerState state = consumers.get(name);
            if (state == null) {
                return;
            }
            consumers.put(name, new ConsumerState(name, state.positions().clone(),
                    state.committed().clone(), false));
            log.add("consumer " + name + " упал — его позиции сброшены к последнему commit");
        }

        public void restart(String name) {
            ConsumerState state = consumers.get(name);
            if (state == null) {
                return;
            }
            long[] positions = new long[partitions];
            System.arraycopy(state.committed(), 0, positions, 0, partitions);
            consumers.put(name, new ConsumerState(name, positions, state.committed().clone(), true));
            log.add("consumer " + name + " перезапущен с offsets коммита");
        }

        public void rebalance() {
            assignment.clear();
            List<String> alive = consumers.values().stream().filter(ConsumerState::alive)
                    .map(ConsumerState::name).toList();
            if (alive.isEmpty()) {
                log.add("нет живых consumers — все партиции без владельца");
                return;
            }
            for (int partition = 0; partition < partitions; partition++) {
                String owner = alive.get(partition % alive.size());
                assignment.computeIfAbsent(owner, key -> new ArrayList<>()).add(partition);
            }
            log.add("rebalance: " + assignment.entrySet().stream()
                    .map(entry -> entry.getKey() + " → " + entry.getValue())
                    .reduce((a, b) -> a + ", " + b).orElse("—"));
        }

        /**
         * Key-based partitioning: the same key always lands on the same partition.
         */
        public KafkaRecord produce(String key, String payload) {
            int partition = Math.floorMod(key.hashCode(), partitions);
            KafkaRecord record = new KafkaRecord(partition, nextOffset++, key, payload);
            logs.get(partition).add(record);
            log.add("produced " + record);
            return record;
        }

        /**
         * Polls one message for the consumer from its assigned partitions.
         */
        public KafkaRecord poll(String consumer) {
            ConsumerState state = consumers.get(consumer);
            if (state == null || !state.alive()) {
                log.add("poll(" + consumer + "): consumer недоступен");
                return null;
            }
            List<Integer> owned = assignment.getOrDefault(consumer, List.of());
            for (int partition : owned) {
                long position = state.positions()[partition];
                List<KafkaRecord> partitionLog = logs.get(partition);
                if (position < partitionLog.size()) {
                    KafkaRecord record = partitionLog.get((int) position);
                    state.positions()[partition] = position + 1;
                    log.add("poll(" + consumer + ") → " + record + " (position "
                            + (position + 1) + ", committed " + state.committed()[partition] + ")");
                    return record;
                }
            }
            log.add("poll(" + consumer + "): нет новых сообщений");
            return null;
        }

        /**
         * Commits the consumer's current positions. When {@code beforeProcessing} is true the
         * commit happens before the work is done — the classic message-loss bug.
         */
        public void commit(String consumer, boolean beforeProcessing) {
            ConsumerState state = consumers.get(consumer);
            if (state == null) {
                return;
            }
            for (int partition : assignment.getOrDefault(consumer, List.of())) {
                state.committed()[partition] = state.positions()[partition];
                groupCommitted[partition] = Math.max(groupCommitted[partition], state.positions()[partition]);
            }
            log.add("commit(" + consumer + ")" + (beforeProcessing
                    ? " ДО обработки: сообщение считается обработанным, хотя работа не выполнена" : ""));
        }
    }

    public record RabbitMessage(long id, String routingKey, String body) {
    }

    // ------------------------------------------------------------------ failure scenarios

    public static final class Rabbit {

        private final ExchangeType type;
        private final Map<String, List<String>> bindings = new LinkedHashMap<>();
        private final Map<String, List<RabbitMessage>> queues = new LinkedHashMap<>();
        private final List<RabbitMessage> deadLetters = new ArrayList<>();
        private final List<String> log = new ArrayList<>();
        private long nextId = 1;

        public Rabbit(ExchangeType type) {
            this.type = type;
            for (String queue : List.of("orders.created", "orders.audit", "orders.dlq")) {
                queues.put(queue, new ArrayList<>());
            }
            bindings.put("orders.created", List.of("order.created", "order.paid"));
            bindings.put("orders.audit", List.of("#"));
        }

        private static boolean topicMatches(String pattern, String key) {
            String[] patternParts = pattern.split("\\.");
            String[] keyParts = key.split("\\.");
            return match(patternParts, 0, keyParts, 0);
        }

        private static boolean match(String[] pattern, int pi, String[] key, int ki) {
            if (pi == pattern.length) {
                return ki == key.length;
            }
            if (pattern[pi].equals("#")) {
                for (int skip = ki; skip <= key.length; skip++) {
                    if (match(pattern, pi + 1, key, skip)) {
                        return true;
                    }
                }
                return false;
            }
            if (ki == key.length) {
                return false;
            }
            if (pattern[pi].equals("*") || pattern[pi].equals(key[ki])) {
                return match(pattern, pi + 1, key, ki + 1);
            }
            return false;
        }

        public ExchangeType type() {
            return type;
        }

        public Map<String, List<String>> bindings() {
            return Map.copyOf(bindings);
        }

        public Map<String, List<RabbitMessage>> queues() {
            Map<String, List<RabbitMessage>> copy = new LinkedHashMap<>();
            queues.forEach((name, list) -> copy.put(name, List.copyOf(list)));
            return copy;
        }

        public List<RabbitMessage> deadLetters() {
            return List.copyOf(deadLetters);
        }

        public List<String> log() {
            return List.copyOf(log);
        }

        public int publish(String routingKey, String body) {
            RabbitMessage message = new RabbitMessage(nextId++, routingKey, body);
            int routed = 0;
            for (Map.Entry<String, List<String>> entry : bindings.entrySet()) {
                for (String binding : entry.getValue()) {
                    if (matches(binding, routingKey)) {
                        queues.get(entry.getKey()).add(message);
                        routed++;
                        log.add("publish '" + routingKey + "' → queue " + entry.getKey()
                                + " (binding '" + binding + "')");
                        break;
                    }
                }
            }
            if (routed == 0) {
                log.add("publish '" + routingKey + "': нет подходящих binding — сообщение отброшено exchange-ом");
            }
            return routed;
        }

        private boolean matches(String binding, String routingKey) {
            return switch (type) {
                case FANOUT -> true;
                case DIRECT -> binding.equals(routingKey);
                case TOPIC -> topicMatches(binding, routingKey);
            };
        }

        public RabbitMessage consume(String queue, boolean ack) {
            List<RabbitMessage> messages = queues.get(queue);
            if (messages == null || messages.isEmpty()) {
                log.add("consume " + queue + ": очередь пуста");
                return null;
            }
            RabbitMessage message = messages.remove(0);
            if (ack) {
                log.add("consume " + queue + " ack " + message.id() + " → сообщение удалено");
            } else {
                deadLetters.add(message);
                log.add("consume " + queue + " nack " + message.id()
                        + " → в DLQ (orders.dlq), исходная очередь не растёт");
            }
            return message;
        }

        public void requeueNack(String queue) {
            List<RabbitMessage> messages = queues.get(queue);
            if (messages != null && !messages.isEmpty()) {
                RabbitMessage message = messages.get(0);
                log.add("nack(requeue=true) " + message.id() + " → сообщение вернулось в голову "
                        + queue + " (риск бесконечного цикла)");
            }
        }
    }

    public record FailureScenario(String title, String summary, List<String> timeline, String takeaway) {
    }
}
