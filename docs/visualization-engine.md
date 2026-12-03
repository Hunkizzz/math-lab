# Visualization engine

Движок отделён от JavaFX-контроллеров: алгоритм генерирует последовательность типизированных
состояний, а UI только рисует выбранный шаг.

## Контракт

```java
public interface StepwiseAlgorithm<I, S> {
    void initialize(I input);
    boolean hasNextStep();
    S nextStep();
    S previousStep();
    S currentState();
    void reset();

    // расширение
    boolean hasPreviousStep();
    int currentIndex();
    int totalSteps();
    Step<S> currentStep();
    List<Step<S>> history();
    void seek(int index);
}
```

Визуализатор дополнительно описывает себя:

```java
public interface Visualizer extends StepwiseAlgorithm<String, Scene> {
    String id();
    String title();
    String category();
    int level();
    String summary();
    String inputHint();
    String defaultInput();
    String code();
    String complexity();
    String caveat();
}
```

Вход — строка, чтобы UI имел одно поле ввода для всех алгоритмов. Формат описан в `inputHint()`
и проверяется парсером (`Inputs`), ошибки бросаются как `VisualizerInputException` с понятным
текстом.

## Почему назад — точно

`RecordedAlgorithm` один раз выполняет алгоритм и сохраняет `List<Step<S>>`, где `S` — immutable
снимок. Переход назад — это `index--`, а не «отмена» мутаций. Поэтому:

- состояние на шаге `i` всегда идентично состоянию, записанному вперёд;
- `seek` — тоже движение по индексу;
- смена входа пересоздаёт trace с нуля.

Тяжёлая часть (построение trace) выполняется в `Task` вне FX-потока, поэтому большой ввод не
подвешивает интерфейс.

## Step

```java
record Step<S>(
    int index,
    S state,
    String title,
    String explanation,
    Map<String,String> variables,
    List<String> callStack,
    Map<String,Integer> counters,
    int codeLine
) {}
```

`TraceBuilder` накапливает переменные, стек вызовов и счётчики, а `add(state, title, explanation)`
фиксирует шаг. Переменные сбрасываются после шага; стек и счётчики сохраняются до изменения.

## Scene

`Scene` — sealed interface: рендерер обязан покрыть все варианты, компилятор проверяет
исчерпываемость.

| Вариант | Для чего |
|---|---|
| `Array` | массивы, указатели, диапазоны, строки (через `texts`) |
| `ListNodes` | связные списки (с пометкой цикла) |
| `StackQueue` | стек/очередь/стек вызовов |
| `HashTable` | bucket-ы и цепочки |
| `Tree` | бинарные деревья (in-order layout) |
| `Graph` | вершины/рёбра, ориентированные, с подписями |
| `Matrix` | DP-таблицы, сетки |
| `Heap` | куча как массив + дерево |
| `Bars` | сортировки, цены, гистограммы |
| `Timeline` | интервалы (Gantt) |
| `Table` | журналы, состояния, результаты |
| `CodeText` | подсветка строки кода |
| `Text` | пояснение |
| `Composite` | несколько панелей в одном шаге |

`s = p + 1` вариант `Array` поддерживает `texts[]` — так строка рисуется как массив символов.

Рендеринг: `SceneRenderers.render(Scene)` → JavaFX-узлы; `SceneView` хостит результат в скролле.
Стили — CSS-классы (`viz-cell`, `viz-cell-active`, `viz-node-visited`, …), поэтому темы
переключаются без перерисовки логики.

## Playback

`Playback` управляет автоматическим воспроизведением через `Timeline`; интервал настраивается
слайдером. Остановка/пауза не влияет на состояние — движок остаётся источником истины.

## Как добавить визуализатор

1. Создайте класс в `algorithms/impl`, наследуйте `AbstractVisualizer`.
2. Реализуйте метаданные (`id`, `title`, `category`, `level`, `summary`, `inputHint`,
   `defaultInput`, `code`, `complexity`, при необходимости `caveat`).
3. В `trace(String input)` выполните **реальный** алгоритм, записывая шаги через `TraceBuilder`:
   каждый шаг — новое immutable-состояние `Scene`.
4. Зарегистрируйте фабрику в `Visualizers`.
5. Запустите `./gradlew test`: `StepEngineTest` автоматически проверит новый визуализатор
   (наличие ≥2 шагов, обратимость, `seek`, `reset`, наличие title/explanation).

Требования к трассировке:
- не «рисовать заранее записанную анимацию» — состояния должны быть вычислены на данном входе;
- объяснять причину шага, а не пересказывать код;
- указывать ограничения модели в `caveat()`.

## Ограничения

- Trace хранится в памяти целиком: для учебных размеров входа это дёшево, но не для n = 10⁶.
  Поэтому у визуализаторов есть лимиты (например, строка ≤ 40 символов, массив ≤ 16 элементов).
- Сцены — концептуальные схемы; они не показывают реальные адреса, регистры и машинные
  инструкции.
- Для задач без визуализатора интерфейс не имитирует выполнение: показывается только разбор.

## Проверяемые гарантии

`StepEngineTest` (параметризован по всем визуализаторам):

- `totalSteps ≥ 2`;
- проход вперёд собирает `totalSteps - 1` переходов;
- при откате состояние на шаге `i` — тот же объект, что был записан вперёд;
- `seek(mid)` и `reset()` дают ожидаемые состояния;
- невалидный ввод даёт объяснимую ошибку;
- смена входа пересчитывает trace.
