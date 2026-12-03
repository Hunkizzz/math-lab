package org.example.interviewlab.messaging;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.example.interviewlab.ui.Cards;
import org.example.interviewlab.ui.Ui;

import java.util.List;
import java.util.Map;

/**
 * Interactive Kafka / RabbitMQ simulators plus delivery-failure scenarios.
 */
public final class MessagingLabView {

    private final VBox kafkaPartitions = new VBox(6);
    private final VBox kafkaConsumers = new VBox(4);
    private final Label kafkaLag = new Label();
    private final TextArea kafkaLog = new TextArea();
    private final ComboBox<String> consumerChoice = new ComboBox<>();
    private final VBox rabbitQueues = new VBox(6);
    private final TextArea rabbitLog = new TextArea();
    private final ComboBox<MessagingSim.ExchangeType> exchangeType = new ComboBox<>();
    private final TextField routingKey = new TextField("order.created");
    private final TextField payload = new TextField("{\"orderId\": 42}");
    private final TextArea failureLog = new TextArea();
    private MessagingSim.Kafka kafka = new MessagingSim.Kafka(3, 2);
    private MessagingSim.Rabbit rabbit = new MessagingSim.Rabbit(MessagingSim.ExchangeType.TOPIC);

    private static List<String> tail(List<String> log) {
        int from = Math.max(0, log.size() - 40);
        return log.subList(from, log.size());
    }

    // ------------------------------------------------------------------ Kafka UI

    public Node build() {
        VBox page = Ui.page();
        Label title = Ui.label("Messaging Lab", "h1");
        Label subtitle = Ui.label("Учебные модели Kafka и RabbitMQ: partitions, offsets, consumer groups, "
                + "exchange/bindings, ACK и DLQ. Это не настоящие брокеры — гарантии доставки "
                + "моделируются упрощённо, зато все механики видны пошагово.", "muted");
        subtitle.setWrapText(true);
        subtitle.setMaxWidth(1000);

        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.getTabs().addAll(
                new Tab("Kafka", kafkaTab()),
                new Tab("RabbitMQ", rabbitTab()),
                new Tab("Сценарии отказов", failuresTab()));
        VBox.setVgrow(tabs, Priority.ALWAYS);
        tabs.setPrefHeight(620);

        page.getChildren().addAll(title, subtitle, tabs);
        renderKafka();
        renderRabbit();
        return Ui.scroll(page);
    }

    private Node kafkaTab() {
        Spinner<Integer> partitionSpinner = new Spinner<>(1, 6, 3);
        Button recreate = Ui.button("Пересоздать topic", () -> {
            kafka = new MessagingSim.Kafka(partitionSpinner.getValue(), 2);
            renderKafka();
        });

        TextField key = new TextField("user-42");
        key.setPrefWidth(120);
        TextField message = new TextField("order created");
        message.setPrefWidth(180);
        Button send = Ui.primary("produce", () -> {
            kafka.produce(key.getText().isBlank() ? "key" : key.getText(),
                    message.getText().isBlank() ? "payload" : message.getText());
            renderKafka();
        });

        Button poll = Ui.button("poll", () -> {
            String consumer = consumerChoice.getValue();
            if (consumer != null) {
                kafka.poll(consumer);
                renderKafka();
            }
        });
        Button commit = Ui.button("commit", () -> {
            String consumer = consumerChoice.getValue();
            if (consumer != null) {
                kafka.commit(consumer, false);
                renderKafka();
            }
        });
        Button commitBefore = Ui.button("commit ДО обработки", () -> {
            String consumer = consumerChoice.getValue();
            if (consumer != null) {
                kafka.commit(consumer, true);
                renderKafka();
            }
        });
        Button crash = Ui.button("crash consumer", () -> {
            String consumer = consumerChoice.getValue();
            if (consumer != null) {
                kafka.crash(consumer);
                renderKafka();
            }
        });
        Button restart = Ui.button("restart", () -> {
            String consumer = consumerChoice.getValue();
            if (consumer != null) {
                kafka.restart(consumer);
                kafka.rebalance();
                renderKafka();
            }
        });
        Button addConsumer = Ui.button("+ consumer", () -> {
            kafka.addConsumer("consumer-" + (kafka.consumers().size() + 1));
            kafka.rebalance();
            renderKafka();
        });
        consumerChoice.setPrefWidth(150);

        HBox produceRow = new HBox(8, Ui.label("key", "small"), key, Ui.label("payload", "small"),
                message, send);
        produceRow.setAlignment(Pos.CENTER_LEFT);
        HBox consumeRow = new HBox(8, consumerChoice, poll, commit, commitBefore, crash, restart, addConsumer);
        consumeRow.setAlignment(Pos.CENTER_LEFT);
        HBox topicRow = new HBox(8, Ui.label("partitions", "small"), partitionSpinner, recreate);
        topicRow.setAlignment(Pos.CENTER_LEFT);

        kafkaLog.setEditable(false);
        kafkaLog.setPrefRowCount(9);
        kafkaLog.getStyleClass().add("mono");

        HBox controls = new HBox(16, topicRow, new VBox(6, produceRow, consumeRow));
        controls.setAlignment(Pos.TOP_LEFT);

        kafkaLag.getStyleClass().add("card-title");

        VBox center = new VBox(8, Ui.label("Партиции", "h3"), kafkaPartitions);
        VBox right = new VBox(8, Ui.label("Consumer group", "h3"), kafkaLag, kafkaConsumers,
                Ui.label("Журнал", "h3"), kafkaLog);
        right.setPrefWidth(430);

        HBox body = new HBox(18, center, right);
        HBox.setHgrow(center, Priority.ALWAYS);
        VBox content = new VBox(12, controls, body);
        content.setPadding(new javafx.geometry.Insets(10));
        return content;
    }

    // ------------------------------------------------------------------ RabbitMQ UI

    private void renderKafka() {
        kafkaPartitions.getChildren().clear();
        List<List<MessagingSim.KafkaRecord>> logs = kafka.logs();
        for (int partition = 0; partition < logs.size(); partition++) {
            HBox row = new HBox(6);
            row.setAlignment(Pos.CENTER_LEFT);
            Label label = Ui.label("p" + partition, "card-title");
            label.setMinWidth(34);
            Label committed = Ui.label("committed " + kafka.committed(partition), "muted", "small");
            row.getChildren().addAll(label, committed);
            for (MessagingSim.KafkaRecord record : logs.get(partition)) {
                boolean consumed = record.offset() < kafka.committed(partition);
                Label chip = Ui.chip(record.offset() + ":" + record.payload(), consumed ? "ok" : "");
                chip.setTooltip(new javafx.scene.control.Tooltip(
                        "key=" + record.key() + " offset=" + record.offset()
                                + (consumed ? " (закоммичено)" : " (не закоммичено)")));
                row.getChildren().add(chip);
            }
            if (logs.get(partition).isEmpty()) {
                row.getChildren().add(Ui.label("(пусто)", "muted", "small"));
            }
            kafkaPartitions.getChildren().add(row);
        }

        kafkaLag.setText("lag: " + kafka.lag() + " · сообщений: " + kafka.totalMessages());
        kafkaConsumers.getChildren().clear();
        Map<String, List<Integer>> assignment = kafka.assignment();
        for (MessagingSim.ConsumerState consumer : kafka.consumers()) {
            List<Integer> owned = assignment.getOrDefault(consumer.name(), List.of());
            HBox row = new HBox(6, Ui.label(consumer.name(), "small"),
                    consumer.alive() ? Ui.chip("alive", "ok") : Ui.chip("dead", "danger"),
                    Ui.label("partitions " + owned, "muted", "small"));
            row.setAlignment(Pos.CENTER_LEFT);
            kafkaConsumers.getChildren().add(row);
        }
        if (consumerChoice.getItems().size() != kafka.consumers().size()) {
            consumerChoice.getItems().setAll(kafka.consumers().stream()
                    .map(MessagingSim.ConsumerState::name).toList());
            consumerChoice.getSelectionModel().selectFirst();
        }
        kafkaLog.setText(String.join("\n", tail(kafka.log())));
    }

    private Node rabbitTab() {
        exchangeType.getItems().setAll(MessagingSim.ExchangeType.values());
        exchangeType.getSelectionModel().select(rabbit.type());
        exchangeType.setOnAction(event -> {
            rabbit = new MessagingSim.Rabbit(exchangeType.getValue());
            renderRabbit();
        });
        Button publish = Ui.primary("publish", () -> {
            rabbit.publish(routingKey.getText(), payload.getText());
            renderRabbit();
        });
        HBox publishRow = new HBox(8, Ui.label("exchange", "small"), exchangeType,
                Ui.label("routing key", "small"), routingKey,
                Ui.label("body", "small"), payload, publish);
        publishRow.setAlignment(Pos.CENTER_LEFT);

        rabbitQueues.setSpacing(8);
        rabbitLog.setEditable(false);
        rabbitLog.setPrefRowCount(10);
        rabbitLog.getStyleClass().add("mono");

        HBox body = new HBox(18, new VBox(8, Ui.label("Очереди и bindings", "h3"), rabbitQueues),
                new VBox(8, Ui.label("Журнал", "h3"), rabbitLog));
        HBox.setHgrow(body.getChildren().get(0), Priority.ALWAYS);
        body.getChildren().get(1).setStyle("-fx-min-width: 420px;");

        VBox content = new VBox(12, publishRow, body,
                Ui.label("DLQ: сообщения с nack без requeue попадают в orders.dlq. "
                        + "Prefetch и ручной ack ограничивают объём неподтверждённой работы.", "muted", "small"));
        content.setPadding(new javafx.geometry.Insets(10));
        return content;
    }

    // ------------------------------------------------------------------ failures

    private void renderRabbit() {
        rabbitQueues.getChildren().clear();
        Map<String, List<String>> bindings = rabbit.bindings();
        Map<String, List<MessagingSim.RabbitMessage>> queues = rabbit.queues();
        for (Map.Entry<String, List<MessagingSim.RabbitMessage>> entry : queues.entrySet()) {
            String queue = entry.getKey();
            HBox header = new HBox(8, Ui.label(queue, "card-title"),
                    Ui.chip("messages: " + entry.getValue().size()),
                    Ui.label("bindings: " + bindings.getOrDefault(queue, List.of()), "muted", "small"));
            header.setAlignment(Pos.CENTER_LEFT);

            FlowPane messages = new FlowPane(5, 5);
            entry.getValue().stream().limit(12).forEach(message ->
                    messages.getChildren().add(Ui.chip("#" + message.id() + " " + message.body())));
            if (entry.getValue().isEmpty()) {
                messages.getChildren().add(Ui.label("(пусто)", "muted", "small"));
            }
            HBox actions = new HBox(6,
                    Ui.small("consume + ack", () -> {
                        rabbit.consume(queue, true);
                        renderRabbit();
                    }),
                    Ui.small("consume + nack → DLQ", () -> {
                        rabbit.consume(queue, false);
                        renderRabbit();
                    }));
            VBox box = new VBox(6, header, messages, actions);
            box.getStyleClass().add("card-flat");
            rabbitQueues.getChildren().add(box);
        }
        if (!rabbit.deadLetters().isEmpty()) {
            FlowPane dlq = new FlowPane(5, 5);
            rabbit.deadLetters().forEach(message ->
                    dlq.getChildren().add(Ui.chip("#" + message.id() + " " + message.body(), "danger")));
            VBox box = new VBox(4, Ui.label("Dead Letter Queue", "h3"), dlq);
            box.getStyleClass().add("card-flat");
            rabbitQueues.getChildren().add(box);
        }
        rabbitLog.setText(String.join("\n", tail(rabbit.log())));
    }

    private Node failuresTab() {
        VBox content = new VBox(10);
        failureLog.setEditable(false);
        failureLog.setPrefRowCount(14);
        failureLog.getStyleClass().add("mono");
        content.getChildren().add(failureLog);
        for (MessagingSim.FailureScenario scenario : MessagingSim.failureScenarios()) {
            VBox card = new VBox(4,
                    Ui.label(scenario.title(), "card-title"),
                    Ui.label(scenario.summary(), "muted", "small"),
                    Ui.button("Проиграть сценарий", () -> {
                        StringBuilder builder = new StringBuilder();
                        builder.append("=== ").append(scenario.title()).append(" ===\n");
                        scenario.timeline().forEach(line -> builder.append(line).append('\n'));
                        builder.append("\nВывод: ").append(scenario.takeaway()).append('\n');
                        failureLog.setText(builder.toString());
                    }));
            card.getStyleClass().add("card-flat");
            content.getChildren().add(card);
        }
        content.getChildren().add(Cards.emptyState("Что важно на интервью",
                "Нужно уметь объяснить разницу at-most-once / at-least-once / exactly-once, "
                        + "источники дублей, роль идемпотентности и почему порядок гарантируется только в партиции.",
                List.of()));
        return new javafx.scene.control.ScrollPane(content);
    }
}
