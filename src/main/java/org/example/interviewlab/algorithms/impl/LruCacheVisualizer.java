package org.example.interviewlab.algorithms.impl;

import org.example.interviewlab.algorithms.AbstractVisualizer;
import org.example.interviewlab.algorithms.Inputs;
import org.example.interviewlab.stepengine.Step;
import org.example.interviewlab.stepengine.TraceBuilder;
import org.example.interviewlab.visualization.Scene;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * LRU cache driven by a sequence of GET/PUT operations, showing MRU→LRU order.
 */
public final class LruCacheVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            class LruCache {
                private final int capacity;
                private final LinkedHashMap<Integer, Integer> map;
            
                LruCache(int capacity) {
                    this.capacity = capacity;
                    this.map = new LinkedHashMap<>(capacity, 0.75f, true);
                }
            
                int get(int key) {
                    Integer value = map.get(key);
                    return value == null ? -1 : value;
                }
            
                void put(int key, int value) {
                    map.put(key, value);
                    if (map.size() > capacity) {
                        Integer eldest = map.keySet().iterator().next();
                        map.remove(eldest);
                    }
                }
            }""";

    private static Scene render(LinkedHashMap<Integer, Integer> map, int capacity,
                                List<String> results, List<String> highlighted, String note) {
        List<List<String>> rows = new ArrayList<>();
        List<Integer> keys = new ArrayList<>(map.keySet());
        java.util.Collections.reverse(keys);
        for (int i = 0; i < keys.size(); i++) {
            int key = keys.get(i);
            rows.add(List.of(i == 0 ? "MRU" : (i == keys.size() - 1 ? "LRU" : ""),
                    String.valueOf(key), String.valueOf(map.get(key))));
        }
        if (rows.isEmpty()) {
            rows.add(List.of("—", "—", "—"));
        }
        Scene.Table order = new Scene.Table(List.of("позиция", "key", "value"), rows, java.util.Set.of(),
                "порядок использования · capacity " + capacity);

        List<List<String>> resultRows = new ArrayList<>();
        for (int i = 0; i < results.size(); i++) {
            resultRows.add(List.of(String.valueOf(i + 1), results.get(i)));
        }
        if (resultRows.isEmpty()) {
            resultRows.add(List.of("—", "—"));
        }
        Scene.Table resultTable = new Scene.Table(List.of("#", "GET"), resultRows, java.util.Set.of(),
                "результаты GET");
        StringBuilder builder = new StringBuilder();
        for (String entry : highlighted) {
            builder.append(entry).append(' ');
        }
        Scene.Text text = new Scene.Text(note + (builder.isEmpty() ? "" : " · " + builder.toString().strip()), "");
        return new Scene.Composite(List.of(order, resultTable, text), "");
    }

    @Override
    public String id() {
        return "lru-cache";
    }

    @Override
    public String title() {
        return "LRU Cache: get/put за O(1)";
    }

    @Override
    public String category() {
        return "Design";
    }

    @Override
    public int level() {
        return 3;
    }

    @Override
    public String summary() {
        return "HashMap + двусвязный список: доступ перемещает ключ в начало, переполнение удаляет "
                + "хвост. Здесь используется LinkedHashMap с accessOrder — та же механика.";
    }

    @Override
    public String inputHint() {
        return "capacity; операции — например: 2; PUT 1 1; PUT 2 2; GET 1; PUT 3 3; GET 2";
    }

    @Override
    public String defaultInput() {
        return "2; PUT 1 1; PUT 2 2; GET 1; PUT 3 3; GET 2";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "O(1) на get и put (амортизированно), O(capacity) памяти.";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        String[] parts = Inputs.parts(input, 1);
        int capacity = Inputs.integer(parts[0]);
        if (capacity <= 0 || capacity > 8) {
            throw new VisualizerInputException("capacity должна быть от 1 до 8");
        }
        LinkedHashMap<Integer, Integer> map = new LinkedHashMap<>(capacity, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<Integer, Integer> eldest) {
                return size() > capacity;
            }
        };
        TraceBuilder<Scene> trace = new TraceBuilder<>();
        List<String> results = new ArrayList<>();
        trace.line(4).var("capacity", capacity)
                .add(render(map, capacity, results, List.of(), "кэш пуст"),
                        "Инициализация",
                        "Ёмкость " + capacity + ". Порядок: MRU (сверху) → LRU (снизу).");

        for (int i = 1; i < parts.length; i++) {
            String operation = parts[i].strip();
            String[] tokens = operation.split("\\s+");
            if (tokens.length == 0) {
                continue;
            }
            String type = tokens[0].toUpperCase();
            trace.line(11).var("операция", operation)
                    .add(render(map, capacity, results, List.of(), "вызов " + operation),
                            "Операция", "Выполняем " + operation + ".");
            if (type.equals("GET")) {
                if (tokens.length < 2) {
                    throw new VisualizerInputException("GET требует ключ: " + operation);
                }
                int key = Inputs.integer(tokens[1]);
                Integer value = map.get(key);
                results.add(String.valueOf(value == null ? -1 : value));
                trace.line(12).var("key", key).var("результат", value == null ? -1 : value)
                        .add(render(map, capacity, results,
                                        value == null ? List.of() : List.of(),
                                        value == null ? "промах: " + key + " отсутствует"
                                                : "попадание: " + key + " → " + value),
                                value == null ? "Промах" : "Попадание",
                                value == null
                                        ? "Ключа " + key + " нет в кэше — возвращаем -1. Порядок не меняется."
                                        : "Ключ " + key + " найден. Доступ переместил его в MRU-позицию.");
            } else if (type.equals("PUT")) {
                if (tokens.length < 3) {
                    throw new VisualizerInputException("PUT требует ключ и значение: " + operation);
                }
                int key = Inputs.integer(tokens[1]);
                int value = Inputs.integer(tokens[2]);
                boolean existed = map.containsKey(key);
                map.put(key, value);
                trace.line(18).var("key", key).var("value", value)
                        .add(render(map, capacity, results,
                                        existed ? List.of("обновлён " + key) : List.of("вставлен " + key),
                                        existed ? "обновление " + key : "вставка " + key),
                                existed ? "Обновление" : "Вставка",
                                existed
                                        ? "Ключ " + key + " уже был — значение обновлено, ключ стал MRU."
                                        : "Ключ " + key + " добавлен как самый свежий.");
                if (map.size() > capacity) {
                    int eldest = map.keySet().iterator().next();
                    map.remove(eldest);
                    trace.line(20).var("вытеснен", eldest)
                            .add(render(map, capacity, results, List.of("вытеснен " + eldest),
                                            "вытесняем LRU: " + eldest),
                                    "Вытеснение",
                                    "Размер превысил ёмкость — удаляем наименее недавно использованный ключ "
                                            + eldest + ".");
                }
            } else {
                throw new VisualizerInputException("Неизвестная операция: " + type + " (ожидались GET/PUT)");
            }
        }
        trace.line(23).var("GET-результаты", results.toString())
                .add(render(map, capacity, results, List.of(), "готово"),
                        "Ответ", "Результаты GET: " + results + ".");
        return trace.build();
    }
}
