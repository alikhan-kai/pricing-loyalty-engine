# Kaspi Real-Time Dynamic Pricing, Commission & Bonus Loyalty Engine

Высокопроизводительная реактивная микросервисная платформа enterprise-уровня для тарификации эквайринга, удержания комиссий мерчантов и динамического расчета бонусов в экосистеме Kaspi (Kaspi QR, Kaspi Pay, Kaspi Red+, Kaspi Жұма) с целевым **SLA < 15 мс**.

---

## Технологический стек

* **Java 21 (LTS)**, **Spring Boot 3.3.5**, **Spring WebFlux** (Reactor Netty EventLoop)
* **Redis 7 + Lua Scripts** — атомарное удержание месячного лимита бонусов (30 000 KZT) и логика Split-Transaction без race conditions
* **MVEL2 Bytecode Rule Engine** — компиляция динамических маркетинговых правил в JVM-байткод на лету
* **Apache Kafka (KRaft) + Reactor Kafka** — неблокирующий стриминг с контролем обратного давления (`Flux.limitRate`)
* **PostgreSQL 16 + R2DBC + Flyway** — неизменяемый журнал проводок двойной записи (Double-Entry Accounting)
* **Elasticsearch 8 + Kibana** — потоковая аналитика лояльности и Burn Rate
* **Micrometer Tracing (Zipkin) + Prometheus + k6** — сквозная трассировка, метрики SLA и стресс-тестирование

---

## Модули проекта

| Модуль | Порт | Назначение |
| :--- | :--- | :--- |
| `common-models` | — | Финансовые Java 21 `record` DTO, энумы тарифов, события Kafka, утилиты банковского округления (`HALF_EVEN`) |
| `pricing-gateway-service` | `8080` | Реактивный шлюз `POST /v1/pricing/evaluate` (L1 Caffeine, MVEL Engine, Redis Lua, Kafka Producer) |
| `bonus-ledger-service` | `8081` | Консьюмер Kafka с Backpressure, Double-Entry Ledger в R2DBC PostgreSQL, индексация в Elasticsearch |
| `rule-management-service` | `8082` | CRUD API управления акциями и широковещательная рассылка `RuleUpdatedEvent` в Kafka |

---

## Сборка и запуск тестов

```bash
./gradlew test build
```

### Поднятие инфраструктуры (Docker Compose)

```bash
docker compose -f docker/docker-compose.yml up -d
```

### Нагрузочное тестирование (k6)

```bash
k6 run load-tests/kaspi-juma-stress.js
```
