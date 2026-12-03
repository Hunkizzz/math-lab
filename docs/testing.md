# UI-тесты: TestFX + Monocle

## Что добавлено

- `org.testfx:testfx-core:4.0.18`
- `org.testfx:testfx-junit5:4.0.18`
- `org.testfx:openjfx-monocle:21.0.2` (headless JavaFX 21)

`TestFxWorkflowTest` — не scene-graph smoke, а **реальные клики** через `FxRobot`:

1. «Алгоритмы» → первая карточка визуализатора → «Выполнить» → проверка, что шаг трассы
   пересчитался.
2. «Песочница» → «Выполнить» → вывод содержит русский текст (`Привет`), то есть проверяется
   и UTF-8 на границе процессов.
3. «Главная» → «Открыть задачу» → вкладка «Подсказки» → «Показать подсказку 1» → активной
   остаётся вкладка «Подсказки» (регрессия старого бага).
4. Переключатель языка → English → breadcrumbs становятся `Dashboard`.

## Как запускается

```bash
./gradlew headlessUiTest   # только TestFX-сценарий на Monocle
./gradlew build            # build → check → headlessUiTest
```

`headlessUiTest` задаёт:

```
-Dtestfx.headless=true
-Dtestfx.robot=glass
-Dglass.platform=Monocle
-Dmonocle.platform=Headless
-Dprism.order=sw
-Djavafx.cachedir=build/javafx-cache
```

`javafx.cachedir` обязателен в этом окружении: `~/.openjfx` недоступен на запись, и без
переопределения `prism_sw.dll` не копируется в кэш.

## Почему TestFX исключён из обычного `test`

На Windows с масштабом 125% Glass-робот TestFX кликает по физическим координатам, а JavaFX
считает их в scene-единицах — клик уходит мимо кнопки. Поэтому:

- `./gradlew test` запускает детерминированные scene-graph тесты (`UiSmokeTest`) и не зависит
  от DPI;
- `./gradlew headlessUiTest` запускает TestFX на Monocle, где координаты совпадают;
- `build`/`check` зависят от `headlessUiTest`, поэтому сценарий всё равно проверяется в сборке.

## Изоляция тестов

JavaFX можно инициализировать только один раз на JVM, поэтому в `build.gradle.kts` стоит
`forkEvery = 1`: каждый тестовый класс получает свой JVM. Это разводит TestFX, `UiSmokeTest`
и Testcontainers-тесты, каждый из которых иначе боролся бы за toolkit.

## Ограничения

- Monocle — headless-платформа: она не проверяет реальные оконные эффекты, DPI и нативные
  диалоги. Для них нужен ручной/скриншотный прогон.
- Headless TestFX не делает скриншотов; визуальная проверка остаётся на `docs/screenshot-*.png`.
- Тест не покрывает drag&drop в Architecture Studio: он проверяется отдельным scene-graph тестом
  `UiSmokeTest.architectureStudioDragsComponents` (синтетические mouse-события).
