package org.example.interviewlab.algorithms.impl;

import org.example.interviewlab.algorithms.AbstractVisualizer;
import org.example.interviewlab.algorithms.Inputs;
import org.example.interviewlab.stepengine.Step;
import org.example.interviewlab.stepengine.TraceBuilder;
import org.example.interviewlab.visualization.Scene;

import java.util.*;

/**
 * Number of islands with BFS flood fill; every visited cell is marked.
 */
public final class IslandsBfsVisualizer extends AbstractVisualizer {

    private static final String CODE = """
            int numIslands(char[][] grid) {
                int count = 0;
                boolean[][] seen = new boolean[grid.length][grid[0].length];
                Deque<int[]> queue = new ArrayDeque<>();
                for (int r = 0; r < grid.length; r++) {
                    for (int c = 0; c < grid[0].length; c++) {
                        if (grid[r][c] == '1' && !seen[r][c]) {
                            count++;
                            queue.add(new int[]{r, c});
                            seen[r][c] = true;
                            while (!queue.isEmpty()) {
                                int[] cell = queue.poll();
                                for (int[] d : DIRS) {
                                    int nr = cell[0] + d[0], nc = cell[1] + d[1];
                                    if (inside(grid, nr, nc) && grid[nr][nc] == '1' && !seen[nr][nc]) {
                                        seen[nr][nc] = true;
                                        queue.add(new int[]{nr, nc});
                                    }
                                }
                            }
                        }
                    }
                }
                return count;
            }""";

    private static final int[][] DIRS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private static Scene render(int[][] grid, Set<Scene.Cell> active, Set<Scene.Cell> visited, String note) {
        return new Scene.Matrix(grid, active, visited, null, null, java.util.Map.of(), note);
    }

    @Override
    public String id() {
        return "islands-bfs";
    }

    @Override
    public String title() {
        return "Number of Islands (BFS)";
    }

    @Override
    public String category() {
        return "Graphs";
    }

    @Override
    public int level() {
        return 2;
    }

    @Override
    public String summary() {
        return "Каждая непосещённая клетка суши запускает BFS-заливку. Счётчик увеличивается только "
                + "при старте нового острова; очередь показывает фронт обхода.";
    }

    @Override
    public String inputHint() {
        return "строки сетки из 0/1 через ';' — например: 11000; 11000; 00100; 00011";
    }

    @Override
    public String defaultInput() {
        return "11000; 11000; 00100; 00011";
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String complexity() {
        return "O(rows × cols) время и память на visited/очередь.";
    }

    @Override
    protected List<Step<Scene>> trace(String input) {
        int[][] grid = Inputs.grid(input);
        if (grid.length == 0 || grid[0].length == 0) {
            throw new VisualizerInputException("Нужна непустая сетка");
        }
        int rows = grid.length;
        int cols = grid[0].length;
        boolean[][] seen = new boolean[rows][cols];
        Set<Scene.Cell> visitedCells = new LinkedHashSet<>();
        Set<Scene.Cell> activeCell = new LinkedHashSet<>();
        int islands = 0;

        TraceBuilder<Scene> trace = new TraceBuilder<>();
        trace.line(2).var("островов", 0)
                .add(render(grid, activeCell, visitedCells, "старт"),
                        "Инициализация",
                        "Сетка " + rows + "×" + cols + ". Ищем сушу среди непосещённых клеток.");

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (grid[r][c] != 1 || seen[r][c]) {
                    continue;
                }
                islands++;
                Deque<int[]> queue = new ArrayDeque<>();
                queue.add(new int[]{r, c});
                seen[r][c] = true;
                visitedCells.add(new Scene.Cell(r, c));
                activeCell = new LinkedHashSet<>(Set.of(new Scene.Cell(r, c)));
                trace.line(8).var("остров", islands).var("старт", "(" + r + ", " + c + ")")
                        .add(render(grid, activeCell, visitedCells, "новый остров #" + islands),
                                "Новый остров",
                                "Клетка (" + r + ", " + c + ") — суша и ещё не посещена. Увеличиваем счётчик и "
                                        + "запускаем BFS-заливку.");
                while (!queue.isEmpty()) {
                    int[] cell = queue.poll();
                    activeCell = new LinkedHashSet<>(Set.of(new Scene.Cell(cell[0], cell[1])));
                    trace.line(12).var("клетка", "(" + cell[0] + ", " + cell[1] + ")")
                            .var("в очереди", queue.size())
                            .counter("посещено", visitedCells.size())
                            .add(render(grid, activeCell, visitedCells, "извлекаем (" + cell[0] + ", " + cell[1] + ")"),
                                    "Извлечение из очереди",
                                    "Обрабатываем клетку (" + cell[0] + ", " + cell[1] + "), в очереди " + queue.size() + ".");
                    List<String> added = new ArrayList<>();
                    for (int[] d : DIRS) {
                        int nr = cell[0] + d[0];
                        int nc = cell[1] + d[1];
                        if (nr >= 0 && nr < rows && nc >= 0 && nc < cols && grid[nr][nc] == 1 && !seen[nr][nc]) {
                            seen[nr][nc] = true;
                            visitedCells.add(new Scene.Cell(nr, nc));
                            queue.add(new int[]{nr, nc});
                            added.add("(" + nr + ", " + nc + ")");
                        }
                    }
                    if (!added.isEmpty()) {
                        trace.line(15).var("добавлено", added.toString()).var("в очереди", queue.size())
                                .add(render(grid, activeCell, visitedCells, "добавили соседей: " + added),
                                        "Расширение острова",
                                        "Суша-соседи " + added + " помечены посещёнными и добавлены в очередь.");
                    }
                }
                trace.line(18).var("остров", islands)
                        .add(render(grid, activeCell, visitedCells, "остров #" + islands + " обойдён"),
                                "Остров обойдён",
                                "Все связанные клетки достигнуты. Всего островов: " + islands + ".");
            }
        }
        activeCell = new LinkedHashSet<>();
        trace.line(21).var("результат", islands)
                .add(render(grid, activeCell, visitedCells, "обход завершён"),
                        "Ответ", "Количество островов: " + islands + ".");
        return trace.build();
    }
}
