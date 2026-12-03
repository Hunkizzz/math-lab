package org.example.interviewlab.algorithms.impl;

import org.example.interviewlab.algorithms.AbstractVisualizer;
import org.example.interviewlab.algorithms.Inputs;
import org.example.interviewlab.stepengine.Step;
import org.example.interviewlab.stepengine.TraceBuilder;
import org.example.interviewlab.visualization.Scene;

import java.util.ArrayList;
import java.util.List;

/**
 * HashMap put-simulation: hash spreading, bucket index, collisions, and the resize/rehash step.
 *
 * <p>It mirrors the structure of OpenJDK's HashMap: power-of-two tables, {@code (n - 1) & hash},
 * separate chaining and a 0.75 load factor. Treeification is not simulated; the UI says so.</p>
 */
public final class HashTableVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            // Упрощённая модель HashMap: цепочки + resize при load factor > 0.75
            void put(int key) {
                int hash = spread(key);
                int index = (capacity - 1) & hash;
                for (Entry e : buckets[index]) {
                    if (e.key == key) { e.value = value; return; }
                }
                buckets[index].add(new Entry(key, value));
                size++;
                if (size > capacity * 0.75) resize();
            }""";

    private static int spread(int key) {
        return key ^ (key >>> 16);
    }

    private static List<List<Integer>> emptyBuckets(int capacity) {
        List<List<Integer>> buckets = new ArrayList<>(capacity);
        for (int i = 0; i < capacity; i++) {
            buckets.add(new ArrayList<>());
        }
        return buckets;
    }

    private static Scene render(List<List<Integer>> buckets, int capacity, int size, String note) {
        List<Scene.Bucket> sceneBuckets = new ArrayList<>();
        for (int i = 0; i < buckets.size(); i++) {
            List<Scene.Entry> entries = new ArrayList<>();
            for (int key : buckets.get(i)) {
                entries.add(new Scene.Entry(String.valueOf(key), "", false));
            }
            sceneBuckets.add(new Scene.Bucket(i, entries));
        }
        return new Scene.HashTable(sceneBuckets, size / (double) capacity, size,
                note + " · hash = key ^ (key >>> 16); index = (n−1) & hash",
                java.util.Set.of(), "");
    }

    @Override
    public String id() {
        return "hashmap-put";
    }

    @Override
    public String title() {
        return "HashMap: buckets, коллизии и resize";
    }

    @Override
    public String category() {
        return "Collections";
    }

    @Override
    public int level() {
        return 2;
    }

    @Override
    public String summary() {
        return "Ключи раскладываются по bucket-ам через (n−1) & spread(hash). Когда цепочка растёт, "
                + "видно коллизию; при превышении load factor 0.75 происходит resize с рехешированием.";
    }

    @Override
    public String inputHint() {
        return "capacity; ключи — например: 8; 5, 13, 21, 7, 1, 9";
    }

    @Override
    public String defaultInput() {
        return "8; 5, 13, 21, 7, 1, 9";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "В среднем O(1) на put; resize — O(n) амортизированно. Худший случай при коллизиях — O(log n) "
                + "для дерева или O(n) для цепочки.";
    }

    @Override
    public String caveat() {
        return "Учебная модель структуры HashMap (цепочки, power-of-two capacity, load factor 0.75). "
                + "Treeification в красно-чёрное дерево и детали OpenJDK не моделируются — это упрощение.";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        String[] parts = Inputs.parts(input, 2);
        int capacity = Inputs.integer(parts[0]);
        int[] keys = Inputs.ints(parts[1]);
        if (capacity < 2 || Integer.bitCount(capacity) != 1) {
            throw new VisualizerInputException("Capacity должна быть степенью двойки (2, 4, 8, 16...)");
        }
        if (keys.length == 0) {
            throw new VisualizerInputException("Нужен хотя бы один ключ");
        }

        TraceBuilder<Scene> trace = new TraceBuilder<>();
        List<List<Integer>> buckets = emptyBuckets(capacity);
        int size = 0;

        trace.line(2).var("capacity", capacity).var("threshold", (int) (capacity * 0.75))
                .add(render(buckets, capacity, size, "старт: " + capacity + " пустых bucket-ов"),
                        "Инициализация",
                        "Таблица на " + capacity + " bucket-ов. Порог resize: " + (int) (capacity * 0.75)
                                + " (0.75 × capacity).");

        for (int key : keys) {
            int hash = spread(key);
            int index = (capacity - 1) & hash;
            trace.line(4).var("key", key).var("hashCode", key).var("spread", hash).var("index", index)
                    .add(render(buckets, capacity, size, "ключ " + key + " → bucket " + index),
                            "Вычисление индекса",
                            "hash = key ^ (key >>> 16) = " + hash + "; index = (capacity − 1) & hash = "
                                    + (capacity - 1) + " & " + hash + " = " + index + ".");
            if (buckets.get(index).contains(key)) {
                trace.line(7).var("результат", "значение обновлено")
                        .add(render(buckets, capacity, size, "ключ уже есть"),
                                "Обновление",
                                "Ключ " + key + " уже в bucket " + index + " — значение перезаписывается, size не меняется.");
                continue;
            }
            boolean collision = !buckets.get(index).isEmpty();
            buckets.get(index).add(key);
            size++;
            trace.line(10).var("size", size).var("loadFactor", String.format("%.3f", size / (double) capacity))
                    .add(render(buckets, capacity, size,
                                    collision ? "коллизия: цепочка в bucket " + index + " выросла"
                                            : "вставка без коллизии"),
                            collision ? "Коллизия" : "Вставка",
                            collision
                                    ? "Bucket " + index + " уже занят → ключ добавляется в цепочку. Поиск в этом bucket-е "
                                    + "станет дороже: сначала сравниваются hashCode, затем equals."
                                    : "Bucket " + index + " был пуст — прямая вставка.");
            if (size > capacity * 0.75) {
                int oldCapacity = capacity;
                capacity *= 2;
                List<List<Integer>> resized = emptyBuckets(capacity);
                for (List<Integer> bucket : buckets) {
                    for (int existing : bucket) {
                        int newIndex = (capacity - 1) & spread(existing);
                        resized.get(newIndex).add(existing);
                    }
                }
                buckets = resized;
                trace.line(12).var("capacity", capacity).var("threshold", (int) (capacity * 0.75))
                        .counter("resize", 1)
                        .add(render(buckets, capacity, size, "resize: " + oldCapacity + " → " + capacity),
                                "Resize и рехеширование",
                                "size = " + size + " превысил 0.75 × " + oldCapacity + ". Таблица удвоена до "
                                        + capacity + ", все ключи пересчитаны по новой маске (capacity − 1).");
            }
        }

        trace.line(14).var("size", size)
                .add(render(buckets, capacity, size, "итоговая таблица"),
                        "Итог",
                        "В таблице " + size + " ключей при capacity " + capacity + ". Load factor = "
                                + String.format("%.2f", size / (double) capacity) + ".");
        return trace.build();
    }
}
