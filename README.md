# Java Interview Lab

Локальная настольная платформа подготовки к техническим собеседованиям уровня
**Senior Java Developer / Staff Engineer / Software Architect**.

Это не каталог статей: каждая тема исследуется через пошаговое выполнение, визуализацию
состояния и эксперименты с входными данными.

- **Java 21 LTS**, Gradle (Kotlin DSL), JavaFX 21, FXML + CSS, Jackson, JUnit 5, SLF4J/Logback, H2.
- Полностью локально: без сервера, без внешней БД, прогресс хранится в одном JSON-файле.
- 89 тем, 99 задач с настоящими тестами, 55 пошаговых визуализаторов, 16 заданий System Design,
  10 production-инцидентов, 40 вопросов для mock interview, 6 этапов Learning Path.

![Dashboard](docs/screenshot-dashboard.png)

![Mathematics](docs/screenshot-mathematics.png)

![Visualizer](docs/screenshot-visualizer.png)

![Sandbox](docs/screenshot-sandbox.png)

---

## Быстрый старт

Требуется JDK 21+. Если JDK 21 не установлен, Gradle сам скачает toolchain (нужна сеть при
первой сборке).

```bash
./gradlew run      # запуск приложения
./gradlew test     # тесты (183 теста, 4 пропускаются без Docker)
./gradlew headlessUiTest  # TestFX-сценарий на Monocle (входит в build)
./gradlew build    # сборка + тесты + headless TestFX + distZip
```

Windows:

```powershell
.\gradlew.bat run
.\gradlew.bat test
.\gradlew.bat build
```

Полезные режимы:

```bash
./gradlew run -Pselftest          # открыть UI, проверить старт и закрыть (CI smoke test)
./gradlew run -Proute=visualizers/binary-search   # открыть конкретный экран
./gradlew distZip                 # дистрибутив в build/distributions/
```

Запуск дистрибутива: распакуйте `build/distributions/java-interview-lab-1.0.0.zip` и выполните
`bin/java-interview-lab` (Windows: `bin\java-interview-lab.bat`).

---

## Что внутри

### Разделы
Dashboard · Learning Path · **JDoc** · Algorithms · **Sandbox** · Java Core · Collections · JVM · Concurrency ·
Spring · Databases · Messaging · Distributed Systems · Kubernetes & SRE · System Design ·
Software Architecture · Mathematics · Mock Interviews · Progress & Analytics · Review Queue.

### JDoc

JDoc — встроенное пространство знаний: документы с блоками, ссылками, якорями, backlinks,
полнотекстовым поиском, вкладками и действиями приложения. Существующие темы и задачи
доступны через read-only адаптеры (`topic:<id>`, `problem:<id>`), а пользовательские
документы редактируются в JDoc Studio и хранятся отдельно от прогресса.

Подробнее: [архитектура](docs/jdoc-architecture.md) · [формат и расширение](docs/jdoc.md) ·
[JSON Schema](docs/jdoc-schema.json).

### Интерактивные лаборатории

| Лаборатория | Что делает | Ограничение |
|---|---|---|
| Algorithm Lab (55 визуализаторов) | реальная трассировка алгоритма, шаг вперёд/назад, изменение входа | для задач без визуализатора честно показывается только разбор |
| Sandbox (Песочница) | свой `public class Main`, stdin, stdout/stderr, примеры, реальная компиляция и запуск в Docker/процессе | без Docker изоляции нет; лимит 256 МБ и 15 с |
| Java Memory Lab | stack/heap, aliasing, string pool, boxing, pass-by-value | концептуальная схема, не карта памяти конкретной JVM |
| Concurrency Lab | race condition, deadlock, visibility | учебная модель JMM, а не сама спецификация |
| Collections Playground | стоимость операций, рост ArrayList, ссылки на HashMap/PriorityQueue | модель роста, не реальные поля OpenJDK |
| SQL Playground | настоящие запросы H2, EXPLAIN, транзакции, N+1, индексы | **H2 по умолчанию**; опционально — реальный PostgreSQL по JDBC URL |
| Mathematics Lab | точные матрицы и определитель через миноры, эрмитовы формы, анализ Basic/Advanced: пределы/разрывы, производные, ε-δ, Тейлор, ряды (Даламбер/Коши/Лейбниц), Фурье, LU/QR/Jacobi/SVD, общий спектр, Гаусс/Стокс/поток на параметрических поверхностях, файловый экспорт графа, символьный интеграл, системы линейных/нелинейных уравнений, Master Theorem, поток поля, сохранение графа, интегралы (кратные, контурные, поверхностные, параметрические), градиентный спуск, комбинаторика, логика, графы (BFS/DFS/Дейкстра/Kruskal/Prim/двудольность/Эйлер/паросочетания), Карацуба/Штрассен/Виноград, CAS, notebook, графики, опциональные Octave/SageMath | численные методы дают приближения; символьный движок поддерживает документированное подмножество выражений |
| NoSQL & Redis Lab | TTL, LRU-eviction, модели данных Redis/Mongo/Cassandra/DynamoDB | учебная модель, не Redis-сервер |
| Messaging Lab | Kafka partitions/offsets/consumer groups, RabbitMQ exchange/bindings/ack/DLQ | симулятор, не брокер |
| Kubernetes & SRE Lab | scheduling, probes, OOMKilled, node loss, rollout/rollback, инциденты | учебный кластер без control plane |
| Distributed Systems Lab | репликация, кворум, CAP-компромисс | концептуальная модель без сети и консенсуса |
| Spring Lab | bean lifecycle, AOP-прокси, self-invocation, propagation | симуляция поведения Spring, контейнер не запускается |
| Architecture Studio | иконки компонентов, drag&drop, инспектор с переименованием/типом, кривые связи со стрелками, шаблоны E-commerce и URL shortener, undo/redo, zoom/Fit, включение/выключение сетки и привязки, экспорт PNG и JSON | локальный редактор, не draw.io |
| PostgreSQL (опция) | реальный EXPLAIN/EXPLAIN ANALYZE на внешнем сервере | нужен свой сервер; в поставку не входит |

### Режимы задач
- **Guided** — пошаговые объяснения, лестница из 5 подсказок, эталонное решение и разбор.
- **Practice** — свой код, реальная компиляция и запуск тестов, диагностика ошибок.
- **Interview** — таймер, подсказки отключены, итоговая оценка.

Код пользователя компилируется с `-proc:none`. Если Docker доступен, он исполняется в
**Docker sandbox** (сеть выключена, read-only ФС, 256 МБ, 1 CPU); иначе — в отдельном процессе с
`-Xmx256m` и таймаутом. Фактический режим виден в статус-баре, на странице задачи и в песочнице.
Без Docker это **не** security sandbox: программа может обращаться к ФС и сети. Не запускайте
чужой код.

### Текст, копирование и термины
- Длинные тексты (условия, разборы, эталонные ответы) сохраняют авторские переводы строк.
- Правая кнопка мыши на любом заголовке/абзаце → «Копировать»; у условий, разделов темы и
  эталонных ответов есть кнопка «Копировать»; код и вывод — обычные `TextArea` с `Ctrl+C`.
- Термины в тексте подчёркнуты и кликабельны: открывается определение и кнопка «Открыть тему»
  (глоссарий из 48 терминов: JMM, happens-before, CAS, MVCC, CAP, DLQ, readiness probe и др.).

### Mock Interview
Смешанная сессия: 5 теоретических вопросов (оценка по ожидаемым ключевым понятиям, а не по
дословному совпадению), блок System Design и алгоритмическая задача с реальным прогоном тестов.
В конце — баллы по компетенциям, сильные/слабые места и план подготовки.

### Прогресс и мотивация
XP и уровни (Foundation → Expert Interview), достижения, серия дней, streak, Review Queue на
основе ошибок и давности, рекомендации следующей темы/задачи, аналитика по направлениям.
Прогресс пишется атомарно (временный файл + переименование) в
`~/.java-interview-lab/progress.json` (переопределяется `-Dinterviewlab.home=/path`).

---

## Архитектура (кратко)

```
org.example.interviewlab
├── content/          модели Topic/Problem/…, загрузка JSON, валидатор каталога
├── stepengine/       StepwiseAlgorithm, Step, TraceBuilder, RecordedAlgorithm
├── visualization/    Scene (sealed), SceneRenderers, SceneView, Playback
├── algorithms/       реестр визуализаторов + реализации
├── runner/           компиляция и изолированное исполнение решений
├── progress/         прогресс, XP, достижения, повторение, аналитика
├── interviews/       генерация сессий и объяснимая оценка
├── learning/         workspace задачи, тема, раздел, поиск, learning path
├── navigation/       Section, Navigator, ViewRouter, ShellController (FXML), Labs
├── dashboard/        стартовый экран
├── javacore/ jvm/ concurrency/ spring/ databases/ messaging/ kubernetes/
│   distributed/ systemdesign/ collections/   интерактивные лаборатории
└── ui/               Ui, MarkdownView, CodeView, Cards, ThemeManager, Dialogs, Toast
```

Ключевые решения:
- **Контент — данные.** Новые темы и задачи добавляются JSON-файлами, перечисленными в
  `content/manifest.json`; навигация и workspace не меняются.
- **Шаги — immutable snapshots.** Алгоритм реально выполняется и записывает состояния; назад —
  это переход по индексу, поэтому состояние восстанавливается точно.
- **UI отделён от логики.** Движок и все симуляторы не зависят от JavaFX и покрыты JUnit-тестами.
- **Тяжёлая работа вне FX-потока.** Трассировка, компиляция и тесты идут в фоновых задачах.

Подробнее: [docs/architecture.md](docs/architecture.md),
[docs/content-model.md](docs/content-model.md),
[docs/visualization-engine.md](docs/visualization-engine.md),
[docs/simulators.md](docs/simulators.md).

---

## Навигация

- **Breadcrumbs** под верхней панелью: `Главная / Алгоритмы / Binary Search`; каждый
  родительский сегмент кликабелен.
- **Фильтр разделов** в сайдбаре (по названию или группе), `Esc` очищает поиск и фильтр.
- **Переключатель языка** в верхней панели (Русский / English); выбор сохраняется в прогрессе.
- `Ctrl+K` — поиск, `Alt+1…9` — быстрые разделы, `Alt+←/→` — история, `Enter` в поле ввода
  визуализатора — выполнить.
- Кнопка «Выполнить» продублирована сверху (слева от поля ввода) и в нижней панели управления,
  поэтому остаётся доступной даже на узких/HiDPI-экранах.

## Локализация (i18n)

- Русский — язык по умолчанию: разделы, заголовки, кнопки, подсказки и breadcrumbs переведены
  (`Главная`, `Алгоритмы`, `Учебный план`, `Прогресс и аналитика`, `Очередь повторения`).
- Переключение на English меняет весь chrome интерфейса; выбор хранится в `progress.json`
  (`locale`) и применяется при следующем запуске.
- Реализация: `I18n` + UTF-8 бандлы `src/main/resources/i18n/messages_ru.properties` и
  `messages_en.properties`; отсутствующий ключ откатывается к русскому, а не показывает сырой ключ.
- Контент (темы, задачи, разборы) авторизован на русском и не машинно-переводится ни в одном
  режиме — это осознанное ограничение, а не недоделка.
- Подробности и инструкция по добавлению языка: [docs/i18n.md](docs/i18n.md).

## Изоляция пользовательского кода

| Режим | Что делает | Когда используется |
|---|---|---|
| Docker sandbox | `--network none`, read-only rootfs, 256 МБ, 1 CPU, pids 128, cap-drop ALL, non-root, tmpfs `/tmp` | Docker установлен и запущен |
| Процесс + таймаут | дочерний JVM, `-Xmx256m`, 20 с, без сетевой изоляции | Docker недоступен; UI показывает предупреждение |

Подробности и ограничения: [docs/sandbox.md](docs/sandbox.md).

## Mathematics Lab

Отдельный офлайн-workspace `math-lab` с левой навигацией:

- **Linear Algebra / Matrix Lab** — точные рациональные матрицы, умножение по шагам, транспонирование, определитель через миноры, LU/QR/SVD, обратная матрица, системы, эрмитовы формы;
- **Analysis Basic / Advanced** — пределы и разрывы, производные, Тейлор/Маклорен, ряды (Даламбер/Коши/Лейбниц), Фурье, ε-δ-проверка, ошибка Тейлора;
- **Integral Calculus** — Симпсон/трапеции, кратные и криволинейные интегралы, смена порядка, параметрические поверхности, поток, Гаусс/Стокс, частные производные, градиентный спуск, поверхность `z=f(x,y)`;
- **Discrete Mathematics** — комбинаторика, логика, графы (BFS/DFS/Дейкстра/Kruskal/Prim/Эйлер/паросочетания), сохранение и экспорт графа;
- **Fast Multiplication** — Карацуба, Штрассен, Виноград, Master Theorem;
- **CAS** — упрощение, раскрытие, производные, первообразные (включая рациональные и по частям), Тейлор, линейные/нелинейные системы;
- **Notebook** — текстовые, формульные, графические, графовые и поверхностные ячейки, сохранение в `progress.json`, экспорт в Markdown;
- **Complex** — арифметика, эрмитовы формы, контурные интегралы, вычеты, ряд Лорана, классификация особенностей;
- **Engines** — встроенный движок всегда работает; GNU Octave и SageMath опциональны.

Подробности, точность и ограничения: [docs/mathematics-lab.md](docs/mathematics-lab.md).

## Тесты и качество

`./gradlew test` запускает 183 теста (4 пропускаются без Docker), а `./gradlew headlessUiTest`
добавляет полноценный TestFX-сценарий на Monocle (он же выполняется в `build` через `check`):

- **все 99 эталонных решений** компилируются и проходят собственные тесты через тот же harness,
  которым пользуется ученик (`ReferenceSolutionsTest`);
- обратимость шагов, `seek`, сброс и пересчёт при смене входа для **каждого** визуализатора;
- сохранение/восстановление прогресса, повреждённый файл, XP, достижения, интервалы повторения;
- компиляция, ошибки компиляции, runtime-исключения и package-private решения в runner;
- SQL: схема, JOIN, EXPLAIN, транзакционные демонстрации, reset;
- Kafka/RabbitMQ: партиционирование, commit/lag, rebalance, routing, DLQ;
- Kubernetes: Pending, readiness, OOMKilled, CrashLoopBackOff, потеря узла;
- интервью: покрытие ключевых понятий, веса компетенций, code round;
- UI smoke test: shell, FXML, router, breadcrumbs, кнопка «Выполнить» и 15 маршрутов
  проверяются на JavaFX-потоке (`UiSmokeTest`);
- **TestFX**: реальные клики по визуализатору, песочнице, вкладкам подсказок и переключателю
  языка (`TestFxWorkflowTest`), headless через **Monocle**; на HiDPI TestFX не запускается в
  обычном `test`, чтобы не зависеть от координат экрана;
- Docker sandbox, PostgreSQL, Kafka и RabbitMQ через Testcontainers — тесты помечены
  `disabledWithoutDocker` и запускаются на машине с Docker (`DockerSandboxTest`,
  `PostgresContainerTest`, `KafkaContainerTest`, `RabbitMqContainerTest`);
- i18n: паритет ключей RU/EN, переключение языка и breadcrumbs (`I18nTest`, `UiSmokeTest`).

Проверка каталога: `Progress → Проверить каталог контента` (уникальность id, ссылки, наличие
решений, тестов, подсказок, вопросов и т.д.).

---

## Как добавить контент

1. Добавьте JSON-файл в `src/main/resources/content/topics/` или `problems/`.
2. Внесите путь в `content/manifest.json`.
3. Запустите `./gradlew test` — валидатор и тест эталонных решений покажут проблемы.

Схемы и примеры: [docs/content-model.md](docs/content-model.md).

---

## Ограничения (осознанные)

- **SQL по умолчанию — H2.** Встроенная H2 отличается от PostgreSQL по планам и деталям MVCC.
  Для настоящих планов есть опциональная вкладка PostgreSQL: подключитесь к своему серверу по JDBC URL
  (сервер и данные — на вашей стороне).
- **Kafka/RabbitMQ/Kubernetes/Spring — учебные модели**, а не реальные системы. Они воспроизводят
  причинно-следственные связи (offsets, ack, DLQ, probes, self-invocation), но не сеть, консенсус
  и поведение конкретных версий.
- **Mathematics Lab — рабочая офлайн-лаборатория**, а не полная замена Wolfram Mathematica:
  поддерживается документированное подмножество символьных преобразований, а численные
  результаты явно помечены как приближённые. См. `docs/mathematics-lab.md`.
- **JMM-симулятор** показывает допустимое поведение, а не все разрешённые переупорядочивания.
- **Runner: Docker sandbox, если доступен.** При наличии Docker код исполняется в контейнере
  без сети, с read-only ФС, лимитом 256 МБ, 1 CPU, 128 PID и non-root пользователем. Если Docker
  не найден, используется дочерний JVM с таймаутом 20 с и лимитом памяти; UI явно предупреждает,
  что полноценная песочница не активна. Режим задаётся `-Dinterviewlab.sandbox=docker|process|auto`.
- **Оценка интервью** основана на покрытии ключевых понятий + результатах тестов; это объяснимо,
  но не заменяет живого интервьюера.
- JavaFX запускается с classpath (через `Launcher`), а не module path: это осознанный выбор для
  простоты сборки; предупреждение JavaFX про unnamed module безвредно.

## Устранение неполадок

- **Первый запуск долгий** — Gradle скачивает JDK 21 toolchain и JavaFX.
- **`JavaFX runtime components are missing`** — запускайте через `./gradlew run` или
  `Launcher`, а не `InterviewLabApplication` напрямую.
- **Не работает компиляция кода** — нужен JDK (не JRE): `javax.tools.JavaCompiler` отсутствует в JRE.
- **Linux без GPU/дисплея** — JavaFX требует графической сессии (Monocle в поставку не входит).
- **HiDPI/маленький экран** — размер окна подстраивается под экран и масштаб; при узком
  дисплее (меньше ~1280 логических пикселей) часть широких панелей доступна через
  горизонтальную прокрутку. Рекомендуемое разрешение — 1440×900 и выше.

## Лицензия

Учебный проект; используйте и изменяйте свободно.
