# Sandbox и Testcontainers

## Видимая песочница (раздел «Песочница»)

Помимо тестового runner-а есть отдельный экран **Sandbox** (`sandbox/SandboxView`):
- редактор `public class Main`;
- stdin, stdout/stderr, примеры (Hello, коллекции, streams, многопоточность);
- кнопка «Выполнить» и фактический режим выполнения;
- лимиты: 200 КБ исходника, 256 МБ heap, 15 с; в Docker — сеть off и read-only ФС.

Для дочернего JVM и контейнера явно задаются
`-Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8`: без этого Windows
писал русский текст в cp866, а родитель читал как UTF-8, и вывод превращался в «кракозябры».
`CodeSandboxTest.printsCyrillicWithoutUnicodeEscapes` проверяет это регрессионно.

Движок — `sandbox/CodeSandbox`: компилирует `Main.java` и запускает его через
`DockerSandbox.runMain` либо через дочерний JVM. Режим также виден в статус-баре приложения
(кликабельный чип) и в баннере на странице каждой задачи.

## Режимы выполнения кода

`SolutionRunner` компилирует решение в процессе приложения (`-proc:none`, `--release 21`) и
выбирает режим исполнения:

| Режим | Изоляция | Как включается |
|---|---|---|
| **Docker sandbox** | контейнер `eclipse-temurin:21-jre`: `--network none`, `--read-only`, `--tmpfs /tmp`, `--memory 256m`, `--cpus 1`, `--pids-limit 128`, `--cap-drop ALL`, `--security-opt no-new-privileges`, `--user 65534:65534` | Docker установлен и daemon запущен (режим `auto`) |
| **Процесс + таймаут** | отдельный JVM, `-Xmx256m`, таймаут 20 с; сеть и ФС **не** изолированы | Docker недоступен или `-Dinterviewlab.sandbox=process` |

Переопределение:

```bash
./gradlew run -Dinterviewlab.sandbox=docker   # требовать Docker, иначе ошибка
./gradlew run -Dinterviewlab.sandbox=process  # всегда процесс (для отладки)
./gradlew run -Dinterviewlab.sandbox=image=... # другой образ (свой JDK 21)
```

UI в рабочем пространстве задачи и в интервью показывает фактический режим. Если Docker не найден,
выводится предупреждение: «Docker sandbox не активен».

## Как устроен Docker-запуск

1. Код компилируется в временный каталог (host).
2. Job JSON и каталог классов монтируются в контейнер read-only.
3. Classpath приложения (jar-ы и каталоги) монтируется по одному read-only (`/cp/0`, `/cp/1`, …),
   чтобы в контейнере были только JDK и классы runner-а.
4. `RunnerMain` читает job, выполняет тесты и печатает `RESULT:{json}`.
5. Родитель ждёт не более 90 с, затем убивает контейнер (`--rm` удаляет его).

Проверяемые гарантии:

- нет сети (`--network none`);
- корневая ФС read-only, писать можно только в tmpfs `/tmp` (64 МБ);
- память/CPU/PID ограничены;
- процесс не root и без capabilities;
- секреты и домашний каталог пользователя не монтируются.

Ограничения:

- Docker daemon сам по себе является границей доверия; при компрометации daemon sandbox не спасёт;
- образ должен быть доступен локально или в registry (первый запуск может скачать его);
- `--user 65534` может конфликтовать с некоторыми настройками Docker Desktop на Windows —
  тогда используйте `-Dinterviewlab.sandbox=process` или свой образ с подходящим пользователем;
- контейнер не ограничивает время CPU жёстко, только wall-clock таймаутом родителя.

## Testcontainers

Добавлены зависимости `org.testcontainers:junit-jupiter` и `org.testcontainers:postgresql`.

- `PostgresContainerTest` — поднимает `postgres:16-alpine`, создаёт таблицу, индекс, выполняет
  `SELECT`, проверяет реальный `EXPLAIN` PostgreSQL через `PostgresLab`.
- `KafkaContainerTest` — `confluentinc/cp-kafka:7.6.1`, produce + consume реального сообщения
  через `kafka-clients`.
- `RabbitMqContainerTest` — `rabbitmq:3.13-alpine`, `queueDeclare`/`basicPublish`/`basicGet`
  через `amqp-client`.
- `DockerSandboxTest` — компилирует и запускает `two-sum` в Docker sandbox и проверяет, что тесты
  проходят через контейнер.

Все четыре теста помечены `@Testcontainers(disabledWithoutDocker = true)`: без Docker они
**пропускаются**, а не падают. На машине с Docker запускаются обычным `./gradlew test`.

```bash
docker version
./gradlew test --tests '*DockerSandboxTest*' --tests '*PostgresContainerTest*' \
  --tests '*KafkaContainerTest*' --tests '*RabbitMqContainerTest*'
```

Если Docker отсутствует, в отчёте будет 4 skipped — это ожидаемо.
