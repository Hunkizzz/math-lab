# Simulators: что моделируется, а что нет

Все симуляторы созданы для обучения причинно-следственным связям. Они **не** заменяют реальные
системы. Это ограничение видно в UI на экране каждой лаборатории.

## Kafka (Messaging Lab)

**Моделируется:** partitions, key-based partition assignment, offsets (position vs committed),
consumer groups, rebalance при изменении состава, падение consumer до commit, повторная доставка,
lag, commit до обработки (потеря сообщения).

**Не моделируется:** сеть, ISR, leader election, retention/compaction, транзакции брокера,
exactly-once на уровне брокера, контроллер KRaft, реальные таймауты.

**Как читать:** lag = суммарное число сообщений минус закоммиченные offsets группы. «Падение»
сбрасывает позиции к committed, поэтому сообщения после commit не переигрываются.

## RabbitMQ (Messaging Lab)

**Моделируется:** direct/fanout/topic exchange, bindings (`*`, `#`), routing key, ack/nack,
dead-letter exchange, исчерпание очереди, отсутствие binding.

**Не моделируется:** кластер, quorum queues, publisher confirms, prefetch в реальном времени,
TTL-таймеры, flow control, shovel/federation.

**Как читать:** nack без requeue → DLQ. Requeue показан отдельной кнопкой, потому что бесконечный
requeue — частая production-ошибка.

## Kubernetes (Kubernetes Lab)

**Моделируется:** nodes, first-fit scheduling по requests, Pending при нехватке ресурсов,
readiness probe, CrashLoopBackOff при плохом образе, OOMKilled при limit < request, потеря узла
и пересоздание подов, rollout/rollback, события.

**Не моделируется:** control plane, kubelet, CNI/CSI, NetworkPolicy, HPA, PDB, affinity,
taints/tolerations, реальные тайминги probes, QoS eviction.

**Как читать:** requests определяют, поместится ли Pod; limits влияют на OOM. Readiness не
убивает Pod — он исключает его из Service endpoints, поэтому из 4 подов 0 Ready при Running.

## Incidents (Kubernetes Lab → Инциденты)

Каждый инцидент — сценарий с evidence (логи, метрики, события, trace, config), набором действий
(правильных и неправильных), root cause и планом восстановления.

**Оценка:** 100 — с первой попытки, 80 — со второй, 60 — с третьей и позже. Неверные действия
дают объяснение последствий, а не просто «неправильно». После трёх попыток root cause
раскрывается — ошибки часть обучения.

## SQL Playground (H2)

**Моделируется реально:** схема, данные, SELECT/JOIN/GROUP BY, EXPLAIN, UPDATE/DELETE, транзакции
с двумя соединениями, non-repeatable read, lost update, влияние индекса, N+1 vs JOIN, сброс БД.

**Не моделируется:** PostgreSQL. Планы H2 отличаются, MVCC и уровни изоляции ведут себя иначе,
нет autovacuum, TOAST, BRIN/GIN, partitioning. Для PostgreSQL-специфики используйте вкладку
**PostgreSQL** в том же Playground: она подключается к вашему серверу по JDBC URL и выполняет
настоящие `EXPLAIN`/`EXPLAIN ANALYZE`. Сервер и данные не поставляются; без подключения доступна
только H2-модель.

## Distributed Systems Lab

**Моделируется:** отставание follower при async-репликации, stale read, кворумная арифметика
W + R > N, поведение при разделении (CP vs AP), необходимость merge после heal.

**Не моделируется:** сеть, задержки, часы, consensus (Raft/Paxos), реальные конфликты,
vector clocks, CRDT.

## Concurrency Lab

**Моделируется:** interleaving read-modify-write с потерей обновления, deadlock через
циклическое ожидание, visibility и volatile.

**Не моделируется:** полный набор переупорядочиваний JMM, JIT-оптимизации, реальные мониторы,
park/unpark, false sharing. Это учебная модель; для проверки гипотез используйте JCStress.

## Java Memory Lab

**Моделируется:** stack-переменные, heap-объекты, aliasing, string pool, кэш Integer,
pass-by-value. Значения `==` и `equals` вычисляются реальным runtime.

**Не моделируется:** адреса, TLAB, compressed oops, поколения, GC-фазы, Metaspace, layout
объектов в конкретной JVM.

## Spring Lab

**Моделируется:** этапы bean lifecycle, роль BeanPostProcessor, создание AOP-прокси,
self-invocation, propagation REQUIRED/REQUIRES_NEW/NESTED, rollback-правила.

**Не моделируется:** реальный контейнер, порядок BPP, CGLIB/JDK proxy детали, транзакционный
менеджер, retry, isolation на уровне БД.

## Collections Playground

**Моделируется:** стоимость операций (таблица), рост ArrayList по формуле OpenJDK
`old + (old >> 1)` с журналом resize.

**Не моделируется:** реальные поля и пороги OpenJDK, treeification, fail-fast итераторы,
ConcurrentHashMap bin locking, GC-влияние.

## Interview Simulator

**Моделируется:** структура интервью (теория, design, code), таймер, оценка по ключевым понятиям,
реальные тесты для кода, компетенции и рекомендации.

**Не моделируется:** смысл свободного текста, качество аргументации за пределами ключевых слов,
поведение интервьюера. Оценка объяснима, но приблизительна — это указано в результате.
