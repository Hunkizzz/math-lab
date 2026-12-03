# Architecture

## Цели

1. Контент и алгоритмы не зависят от JavaFX — их можно тестировать и переиспользовать.
2. Новый экран/тема/задача добавляются без переписывания навигации.
3. Тяжёлые вычисления не блокируют UI-поток.
4. Прогресс локальный, предсказуемый и переживает перезапуск.

## Слои и зависимости

```
ui/ ──────────────► navigation/ ──────────► learning/, dashboard/, labs
 │                        │                        │
 │                        ▼                        ▼
 └────────────► visualization/ ◄──── algorithms/ (Visualizer)
                         │
                         ▼
                    stepengine/  (без JavaFX)
                         
content/  ◄── почти все экраны читают каталог
progress/ ◄── прогресс, XP, повторение (только Jackson + java.time)
runner/   ◄── компиляция/исполнение (javax.tools + ProcessBuilder)
```

- `stepengine`, `content`, `progress`, `runner` не импортируют JavaFX (кроме `javax.tools`/IO).
- `visualization` — JavaFX-слой поверх `scene`-модели: `Scene` (sealed interface) и рендереры.
- `algorithms` содержит визуализаторы и реестр; зависит от `stepengine` и `visualization`.
- `navigation/ViewRouter` — единственное место, где route превращается в конкретный экран.
- `ui` — общие примитивы (Ui, MarkdownView, CodeView, Cards, ThemeManager, Dialogs, Toast).

## Запуск приложения

1. `Launcher.main` вызывает `InterviewLabApplication`.
2. `AppContext.create()` загружает каталог, открывает `ProgressStore`, создаёт `SolutionRunner`.
3. `ShellController.load()` грузит FXML (`fxml/main-shell.fxml`), строит sidebar/topbar/statusbar,
   подключает `ViewRouter` и `Navigator`.
4. `Navigator` хранит историю route-ов, а `ViewRouter` создаёт view-объект при каждом переходе.
5. Тема применяется к `Scene` через `ThemeManager`; палитры — `css/base.css` + `dark.css`/`light.css`.

Почему `Launcher`, а не `Application` напрямую: при JavaFX на classpath JVM отказывается
запускать main-класс, наследующий `Application` («JavaFX runtime components are missing»).
Отдельный launcher обходит эту проверку, сохраняя простую сборку без module path.

## Потоки

- **FX Application Thread** — только отрисовка и обработка событий.
- **Трассировка визуализатора** — `Task<Visualizer>` в отдельном потоке; на FX возвращается уже
  готовый immutable trace.
- **Компиляция/тесты решения** — `Task<RunResult>`; компиляция in-process с `-proc:none`,
  исполнение — отдельный JVM-процесс (`SolutionRunner`).
- **Автопроигрывание** — `Timeline` (JavaFX), который лишь двигает индекс по готовому trace.

## Прогресс

`ProgressStore`:
- JSON-файл `~/.java-interview-lab/progress.json` (override: `-Dinterviewlab.home=...`);
- загрузка при старте, повреждённый файл копируется в `progress.json.corrupt-<ts>`;
- сохранение атомарное: `progress.json.tmp` → `Files.move(REPLACE_EXISTING, ATOMIC_MOVE)`.

`ProgressService` — фасад: события (решение задачи, тема, интервью, лаборатория), аналитика
(общий процент, проценты по разделам, слабые задачи, следующая рекомендация, очередь повторения).
`GamificationService` — XP/уровни/достижения; `ReviewService` — интервалы.

## Изоляция пользовательского кода

`SolutionRunner`:
1. создаёт временный каталог и компилирует `Solution.java` + `ListNode.java` + `TreeNode.java`
   (`--release 21 -proc:none -encoding UTF-8`);
2. пишет job JSON (problem id, сигнатура, тесты);
3. выбирает режим:
   - **Docker sandbox** (если Docker доступен): контейнер `eclipse-temurin:21-jre` с
     `--network none`, `--read-only`, `--tmpfs /tmp`, `--memory 256m`, `--cpus 1`,
     `--pids-limit 128`, `--cap-drop ALL`, non-root; классы и classpath монтируются read-only;
   - **fallback**: дочерний `java -Xmx256m -XX:+UseSerialGC` с таймаутом 20 с;
4. ждёт результат, при превышении времени уничтожает процесс/контейнер;
5. парсит единственную строку `RESULT:{json}` (`RunnerProcess`).

`ExecutionMode` (`auto`/`docker`/`process`) задаётся `-Dinterviewlab.sandbox=...`.
`executionModeLabel()` возвращает фактический режим, и UI показывает его пользователю.

Границы:
- Docker-режим изолирует сеть и ФС, но daemon остаётся границей доверия;
- fallback **не** является sandbox: код может читать/писать файлы и ходить в сеть;
- annotation processing отключён, размер исходника ограничен 200 КБ.

Testcontainers используется в тестах (`PostgresContainerTest`, `DockerSandboxTest`) и
пропускается без Docker (`disabledWithoutDocker`).

## Навигация и расширение

- `Section` — статические разделы sidebar-а.
- `Navigator` — история, back/forward, рефреш; route-строки (`problems/two-sum`,
  `topics/algo-dp`, `visualizers/binary-search`, `design/<id>`, `incidents/<id>`).
- `ViewRouter` — switch/if по route; новый экран = один case + один класс view.
- `Labs` — реестр лабораторий, привязанных к разделу; в UI попадают только реализованные.

## Ошибки и логирование

- Пользовательские ошибки ввода визуализатора → `VisualizerInputException` с понятным текстом,
  отображается в панели, не роняет приложение.
- Ошибки компиляции/исполнения кода → структурированный `RunResult`, показывается построчно.
- Непредвиденное — SLF4J/Logback (`logback.xml`), файл в `${java.io.tmpdir}/java-interview-lab.log`.

## Тестовая стратегия

- Юнит-тесты движка, контента, прогресса, симуляторов, runner-а — без JavaFX.
- Сквозной тест каталога: **каждое** эталонное решение компилируется и проходит свои тесты через
  production-harness.
- Smoke-запуск UI: `./gradlew run -Pselftest` (создаёт окно, проверяет shell/dashboard, закрывается).
