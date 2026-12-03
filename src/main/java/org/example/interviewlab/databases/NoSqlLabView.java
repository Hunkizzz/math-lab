package org.example.interviewlab.databases;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.example.interviewlab.ui.Ui;

import java.util.*;

/**
 * NoSQL lab: a Redis-style key/value model with TTL and LRU eviction, plus data-model comparison.
 * It is a teaching model, not a Redis server.
 */
public final class NoSqlLabView {

    private final Map<String, Entry> store = new LinkedHashMap<>();
    private final List<String> log = new ArrayList<>();
    private final int maxKeys = 6;
    private final Label clock = new Label();
    private final VBox keysBox = new VBox(4);
    private final VBox logBox = new VBox(3);
    private final TextField command = new TextField("SET user:42 Alice");
    private long tick;

    public Node build() {
        VBox page = Ui.page();
        Label title = Ui.label("NoSQL & Redis Lab", "h1");
        Label subtitle = Ui.label("Учебная модель key-value хранилища: TTL, LRU-eviction и типичные "
                + "паттерны доступа. Не настоящий Redis: команды упрощены, персистентность и кластер "
                + "не моделируются.", "muted");
        subtitle.setWrapText(true);
        subtitle.setMaxWidth(1000);

        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.getTabs().addAll(new Tab("Redis (модель)", redisTab()), new Tab("Модели данных", modelsTab()));
        VBox.setVgrow(tabs, Priority.ALWAYS);
        tabs.setPrefHeight(580);
        page.getChildren().addAll(title, subtitle, tabs);
        render();
        return Ui.scroll(page);
    }

    private Node redisTab() {
        VBox content = new VBox(10);
        command.setOnAction(event -> execute());
        HBox input = new HBox(8, command, Ui.primary("Выполнить", this::execute),
                Ui.button("tick +1 (время идёт)", this::tickTime));
        input.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(command, Priority.ALWAYS);

        clock.getStyleClass().add("card-title");
        keysBox.getStyleClass().add("card");
        logBox.getStyleClass().add("card");
        content.getChildren().addAll(input, clock,
                Ui.label("Поддерживаются: SET k v, GET k, DEL k, EXPIRE k seconds, TTL k, INCR k, "
                        + "LPUSH k v (значение — список через запятую).", "muted", "small"),
                keysBox, Ui.label("Журнал", "h3"), logBox);
        content.setPadding(new javafx.geometry.Insets(8));
        return new javafx.scene.control.ScrollPane(content);
    }

    private void tickTime() {
        tick++;
        List<String> expired = new ArrayList<>();
        store.entrySet().removeIf(entry -> {
            boolean isExpired = entry.getValue().expiresAt() >= 0 && entry.getValue().expiresAt() <= tick;
            if (isExpired) {
                expired.add(entry.getKey());
            }
            return isExpired;
        });
        if (!expired.isEmpty()) {
            log.add("tick " + tick + ": истёк TTL у " + expired);
        } else {
            log.add("tick " + tick + ": изменений нет");
        }
        render();
    }

    private void execute() {
        String line = command.getText() == null ? "" : command.getText().strip();
        if (line.isEmpty()) {
            return;
        }
        String[] parts = line.split("\\s+");
        String op = parts[0].toUpperCase();
        try {
            switch (op) {
                case "SET" -> {
                    require(parts, 3, "SET key value");
                    put(parts[1], parts[2]);
                    log.add("OK: SET " + parts[1]);
                }
                case "GET" -> {
                    require(parts, 2, "GET key");
                    Entry entry = get(parts[1]);
                    log.add(entry == null ? "(nil): " + parts[1] : "\"" + entry.value() + "\"");
                }
                case "DEL" -> {
                    require(parts, 2, "DEL key");
                    Entry removed = store.remove(parts[1]);
                    log.add(removed == null ? "(integer) 0" : "(integer) 1");
                }
                case "EXPIRE" -> {
                    require(parts, 3, "EXPIRE key seconds");
                    Entry entry = store.get(parts[1]);
                    if (entry == null) {
                        log.add("(integer) 0 — ключа нет");
                    } else {
                        int seconds = Integer.parseInt(parts[2]);
                        store.put(parts[1], new Entry(entry.value(), tick + seconds, tick));
                        log.add("(integer) 1 — TTL " + seconds + " c");
                    }
                }
                case "TTL" -> {
                    require(parts, 2, "TTL key");
                    Entry entry = store.get(parts[1]);
                    if (entry == null) {
                        log.add("(integer) -2 — ключа нет");
                    } else if (entry.expiresAt() < 0) {
                        log.add("(integer) -1 — TTL не задан");
                    } else {
                        log.add("(integer) " + Math.max(0, entry.expiresAt() - tick));
                    }
                }
                case "INCR" -> {
                    require(parts, 2, "INCR key");
                    Entry entry = store.get(parts[1]);
                    int current = entry == null ? 0 : parseOrZero(entry.value());
                    put(parts[1], String.valueOf(current + 1));
                    log.add("(integer) " + (current + 1));
                }
                case "LPUSH" -> {
                    require(parts, 3, "LPUSH key value");
                    Entry entry = store.get(parts[1]);
                    String value = entry == null || entry.value().isBlank()
                            ? parts[2] : parts[2] + "," + entry.value();
                    put(parts[1], value);
                    log.add("(integer) " + value.split(",").length);
                }
                default -> log.add("ERR неизвестная команда: " + op);
            }
        } catch (RuntimeException e) {
            log.add("ERR " + e.getMessage());
        }
        render();
    }

    private void require(String[] parts, int count, String usage) {
        if (parts.length < count) {
            throw new IllegalArgumentException("ожидалось: " + usage);
        }
    }

    private int parseOrZero(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private Entry get(String key) {
        Entry entry = store.get(key);
        if (entry == null) {
            return null;
        }
        Entry touched = new Entry(entry.value(), entry.expiresAt(), tick);
        store.put(key, touched);
        return touched;
    }

    private void put(String key, String value) {
        if (!store.containsKey(key) && store.size() >= maxKeys) {
            String victim = store.entrySet().stream()
                    .min(Comparator.comparingLong(entry -> entry.getValue().lastAccess()))
                    .map(Map.Entry::getKey).orElse(null);
            if (victim != null) {
                store.remove(victim);
                log.add("eviction (allkeys-lru): вытеснен " + victim + " при maxmemory=" + maxKeys);
            }
        }
        Entry existing = store.get(key);
        long expiresAt = existing == null ? -1 : existing.expiresAt();
        store.put(key, new Entry(value, expiresAt, tick));
    }

    private void render() {
        clock.setText("tick = " + tick + " · ключей " + store.size() + " / " + maxKeys
                + " · политика allkeys-lru");
        keysBox.getChildren().clear();
        if (store.isEmpty()) {
            keysBox.getChildren().add(Ui.label("Хранилище пусто", "muted", "small"));
        }
        store.forEach((key, entry) -> {
            String ttl = entry.expiresAt() < 0 ? "без TTL"
                    : "TTL " + Math.max(0, entry.expiresAt() - tick) + " c";
            HBox row = new HBox(10, Ui.label(key, "mono", "small"), Ui.label("= " + entry.value(), "small"),
                    Ui.hSpacer(), Ui.chip(ttl, entry.expiresAt() >= 0 ? "warn" : ""));
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("card-flat");
            keysBox.getChildren().add(row);
        });
        logBox.getChildren().clear();
        for (int i = Math.max(0, log.size() - 8); i < log.size(); i++) {
            logBox.getChildren().add(Ui.label(log.get(i), "mono", "small"));
        }
    }

    private Node modelsTab() {
        VBox content = new VBox(10);
        content.getChildren().addAll(
                model("Redis", "Key-value + структуры: strings, lists, sets, sorted sets, hashes, streams.",
                        "Плюсы: микросекундные операции, TTL, атомарные команды, sorted set для рейтингов.",
                        "Ограничения: данные в памяти, ограниченный объём, нет сложных запросов, "
                                + "кластер требует продуманного key design и hash tags."),
                model("MongoDB", "Документная БД: JSON-подобные документы, вложенность, индексы.",
                        "Плюсы: гибкая схема, удобно для агрегатов, богатый query language.",
                        "Ограничения: денормализация и согласованность вложенных данных, размер документа, "
                                + "осторожность с transaction across documents."),
                model("Cassandra", "Wide-column: partition key + clustering columns, eventual consistency.",
                        "Плюсы: линейное масштабирование записи, multi-DC, tunable consistency.",
                        "Ограничения: модель под запрос (query-first), нет JOIN, дорогие ad-hoc запросы, "
                                + "tombstones и compaction."),
                model("DynamoDB", "Managed key-value/document: partition key + sort key, secondary indexes.",
                        "Плюсы: предсказуемая latency на любом масштабе, TTL, streams, on-demand capacity.",
                        "Ограничения: hot partitions, стоимость сканов, ограничения по размеру item, "
                                + "vendor lock-in."));
        content.getChildren().add(Ui.label("Модель данных выбирается под шаблоны доступа, а не под "
                + "привычную схему. Сначала — запросы и их частота, затем ключи и индексы.", "muted", "small"));
        return new javafx.scene.control.ScrollPane(content);
    }

    private Node model(String name, String what, String pros, String cons) {
        VBox card = Ui.card(Ui.label(name, "h2"), Ui.label(what, "small"),
                Ui.label("Плюсы: " + pros, "ok-text", "small"),
                Ui.label("Ограничения: " + cons, "warn-text", "small"));
        return card;
    }

    private record Entry(String value, long expiresAt, long lastAccess) {
    }
}
