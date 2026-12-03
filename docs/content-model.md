# Content model

Весь учебный контент — данные. Код читает JSON и не знает, сколько тем или задач существует.

## Каталог

```
src/main/resources/content/
├── manifest.json          список файлов каталога
├── topics/*.json          массивы Topic
├── problems/*.json        массивы Problem
├── learning-path.json     массив LearningStage
├── system-design.json     массив SystemDesignTask
├── incidents.json         массив IncidentScenario
└── interview-bank.json    массив InterviewBankItem
```

`manifest.json`:

```json
{
  "topics": ["content/topics/java-core.json", "..."],
  "problems": ["content/problems/arrays.json", "..."],
  "learningPath": "content/learning-path.json",
  "systemDesign": "content/system-design.json",
  "incidents": "content/incidents.json",
  "interviewBank": "content/interview-bank.json"
}
```

Загрузка: `ContentRepository.loadDefault()` → Jackson (`FAIL_ON_UNKNOWN_PROPERTIES` включён) →
дубликаты id запрещены. Валидация: `ContentValidator` (запускается тестом и из UI).

## Topic

| Поле | Тип | Обязательность |
|---|---|---|
| `id` | kebab-case string | да |
| `title`, `section`, `summary` | string | да |
| `levels` | int[1..5] | да |
| `prerequisites`, `related` | string[] (существующие topic id) | да (может быть []) |
| `tags` | string[] | да |
| `sections` | `{heading, body}`[] | ≥5 |
| `questions` | `{question, answer, level}`[] | ≥2, ответ ≥30 символов |
| `practiceProblemIds` | string[] | может быть [] |

`body` — Markdown-подмножество: `#/##/###`, списки, `**bold**`, `` `code` ``, ```java```,
цитаты. Рендерится `MarkdownView`.

## Problem

| Поле | Комментарий |
|---|---|
| `id`, `title`, `category` | `id` уникален; `category` — раздел каталога |
| `level` | 1..5 |
| `difficulty` | `EASY / MEDIUM / HARD / EXPERT` |
| `tags`, `prerequisites`, `related` | ссылки на существующие id |
| `visualizerId` | id из `Visualizers` или null |
| `statement` | `description`, `input`, `output`, `constraints[]`, `examples[]`, `edgeCases[]` |
| `hints` | ровно 5: направление → паттерн → структура → идея → псевдокод |
| `solution` | `approach`, `code`, `lineNotes[]`, `correctness`, `timeComplexity`, `spaceComplexity`, `mistakes[]`, `alternatives[]`, `interviewQuestions[]`, `followUps[]` |
| `signature` | `method`, `params[]`, `returns`, `unordered`, `mutatesFirstArg` |
| `tests` | `{name, input, expected, visible}`[] (≥3) |
| `criteria` | `correctness`, `efficiency`, `independence`, `explanation` |

### Signature и тесты

`params` — типы из списка: `int, long, double, boolean, String, int[], int[][], String[], char[],
ListNode, TreeNode`.

`returns` — те же + `List<Integer>, ListNode, TreeNode, void`.

Кодирование тестов:

| Тип | `input` (JSON-массив аргументов) | `expected` |
|---|---|---|
| `int[]` | `[[1,2,3]]` | `[1,2,3]` |
| `int[][]` | `[[[1,3],[2,6]]]` | `[[1,6]]` |
| `String` | `["abc"]` | `"cba"` |
| `char[]` | `["abc"]` | `"cba"` |
| `ListNode` | `[[1,2,3]]` (значения) | `[3,2,1]` |
| `TreeNode` | `[[3,9,20,null,null,15,7]]` (level-order) | тот же формат |
| `void` + `mutatesFirstArg` | `[[3,1,2]]` | ожидаемое состояние первого аргумента |

`unordered: true` — сравнение массивов как мультимножеств (порядок не важен).

### Handle цикла

Runner строит список без цикла. Для задач про цикл используйте сигнатуру с массивом и позицией:

```json
"signature": {"method": "hasCycle", "params": ["int[]", "int"], "returns": "boolean"}
```

`pos = -1` — цикла нет; `pos >= 0` — хвост ссылается на узел `pos`. Решение строит список само.

## SystemDesignTask

`id, title, level, prompt, functional[], nonFunctional[], constraints[], estimation[], dataModel[],
failureAnalysis[], bottlenecks[], tradeoffs[], alternatives[], checklist[]`.

Оценивание не автоматическое: чек-лист отмечается пользователем, прогресс сохраняется в
`notes` (`design:<id>:<item>`).

## IncidentScenario

`id, title, severity, service, summary, evidence[{id,kind,label,content}], actions[{id,label,correct,result}],
rootCause, resolutionSteps[], explanation`.

Требования валидатора: ≥3 evidence, ≥1 correct и ≥1 incorrect action, непустой rootCause.

## InterviewBankItem

`id, category, level, type, question, answer, keywords[], followUps[]`.

`keywords` — ожидаемые понятия; покрытие считается как доля найденных (регистронезависимо).
Это осознанно объяснимая, но ограниченная оценка: синонимы не учитываются.

## LearningStage

`id, title, level, goal, description, topicIds[], checkpointProblemIds[]`.

## Как добавить тему/задачу

1. Создайте JSON-файл (массив) в `content/topics` или `content/problems`.
2. Добавьте путь в `manifest.json`.
3. Запустите `./gradlew test`:
   - `ContentLoadTest` проверит структуру и ссылки;
   - `ReferenceSolutionsTest` скомпилирует и прогонит все тесты эталонных решений.
4. Откройте **Progress → Проверить каталог контента** для отчёта в UI.

## Правила качества

- Разделяйте спецификацию, детали реализации и учебные упрощения.
- Не утверждайте того, что нельзя защитить на интервью.
- Для сложности указывайте и время, и память, и условия (амортизация, худший случай).
- В `mistakes` — реальные ошибки, а не общие слова.
- Тесты должны включать edge cases (пусто, один элемент, отрицательные, дубликаты).
