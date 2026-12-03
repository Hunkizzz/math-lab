package org.example.interviewlab.algorithms;

import org.example.interviewlab.algorithms.impl.*;

import java.util.*;
import java.util.function.Supplier;

/**
 * Registry of all step-by-step visualisers.
 *
 * <p>Factories (not instances) are stored because a visualiser owns mutable trace state. Adding a
 * new algorithm means writing one class and one {@code register(...)} line — no UI changes.</p>
 */
public final class Visualizers {

    private static final Map<String, Supplier<Visualizer>> FACTORIES = new LinkedHashMap<>();

    static {
        register(BinarySearchVisualizer::new);
        register(TwoPointersVisualizer::new);
        register(TwoSumHashVisualizer::new);
        register(BestTimeStockVisualizer::new);
        register(KadaneVisualizer::new);
        register(SlidingWindowVisualizer::new);
        register(PrefixProductsVisualizer::new);
        register(ReverseLinkedListVisualizer::new);
        register(ValidParenthesesVisualizer::new);
        register(HashTableVisualizer::new);
        register(TreeBfsVisualizer::new);
        register(TreeInorderVisualizer::new);
        register(IslandsBfsVisualizer::new);
        register(GraphDfsVisualizer::new);
        register(ClimbingStairsVisualizer::new);
        register(LcsVisualizer::new);
        register(HeapVisualizer::new);
        register(MonotonicStackVisualizer::new);
        register(MergeIntervalsVisualizer::new);
        register(SubsetsVisualizer::new);
        register(TopologicalSortVisualizer::new);
        register(UnionFindVisualizer::new);
        register(DijkstraVisualizer::new);
        register(LruCacheVisualizer::new);
        register(MergeSortVisualizer::new);
        register(ConcurrencyRaceVisualizer::new);
        register(ConcurrencyDeadlockVisualizer::new);
        register(ConcurrencyVisibilityVisualizer::new);
        register(JvmMemoryVisualizer::new);
        register(MatrixSpiralVisualizer::new);
        register(MatrixRotateVisualizer::new);
        register(MatrixZeroesVisualizer::new);
        register(MatrixSearchVisualizer::new);
        register(MatrixMultiplyVisualizer::new);
        register(CharFrequencyVisualizer::new);
        register(TreeKthSmallestVisualizer::new);
        register(BstInsertSearchVisualizer::new);
        register(TreeRightViewVisualizer::new);
        register(AvlTreeVisualizer::new);
        register(RedBlackTreeVisualizer::new);
        register(BTreeVisualizer::new);
        register(EuclidGcdVisualizer::new);
        register(ExtendedEuclidVisualizer::new);
        register(ModPowVisualizer::new);
        register(SieveVisualizer::new);
        register(FactorizationVisualizer::new);
        register(GaussianEliminationVisualizer::new);
        register(FastDoublingVisualizer::new);
        register(PascalTriangleVisualizer::new);
        register(KmpVisualizer::new);
        register(WordLadderVisualizer::new);
        register(FenwickVisualizer::new);
        register(SegmentTreeVisualizer::new);
        register(NQueensVisualizer::new);
        register(TokenBucketVisualizer::new);
    }

    private Visualizers() {
    }

    private static void register(Supplier<Visualizer> factory) {
        Visualizer sample = factory.get();
        FACTORIES.put(sample.id(), factory);
    }

    public static Optional<Visualizer> find(String id) {
        Supplier<Visualizer> factory = FACTORIES.get(id);
        return factory == null ? Optional.empty() : Optional.of(factory.get());
    }

    public static Visualizer create(String id) {
        return find(id).orElseThrow(() -> new IllegalArgumentException("Unknown visualizer: " + id));
    }

    public static boolean has(String id) {
        return FACTORIES.containsKey(id);
    }

    public static List<String> ids() {
        return List.copyOf(FACTORIES.keySet());
    }

    /**
     * Metadata-only instances, ordered by category then title.
     */
    public static List<Visualizer> catalog() {
        List<Visualizer> list = new ArrayList<>();
        FACTORIES.values().forEach(factory -> list.add(factory.get()));
        list.sort(java.util.Comparator.comparing(Visualizer::category).thenComparing(Visualizer::title));
        return list;
    }

    public static Map<String, List<Visualizer>> byCategory() {
        Map<String, List<Visualizer>> grouped = new LinkedHashMap<>();
        for (Visualizer visualizer : catalog()) {
            grouped.computeIfAbsent(visualizer.category(), key -> new ArrayList<>()).add(visualizer);
        }
        return grouped;
    }
}
