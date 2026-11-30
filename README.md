# 🎮 Game Calendar

Серверная часть сервиса игрового календаря и расписания активностей: события (ивенты) с проверкой пересечений по времени и ежедневные награды с идемпотентным клеймом и корректным определением «игрового дня» по часовому поясу.

## Возможности

- **Ивенты** — создание и чтение событий с типом (`RAID`, `PVP`, `SEASONAL`, `OTHER`), проверкой `end > start` и защитой от пересечений для одного организатора.
- **Ежедневные награды** — конфигурируемые награды (`currency`, `item`), статус доступности и клейм с защитой от двойного получения на уровне БД.
- **Игровой день** — сброс наград в настраиваемом часовом поясе и часе (по умолчанию `Europe/Moscow`, 05:00), а не по UTC-полуночи.
- **Аутентификация** — JWT (stateless), регистрация и логин, роли (`PLAYER`, `ORGANIZER`, `ADMIN`).
- **Веб-интерфейс** — статические страницы для демонстрации: вход/регистрация, список и создание ивентов, экран наград.
- **Календарь** — месячная сетка 7×N с кратким отображением ивентов (по типу) и бейджем ежедневной награды на текущем игровом дне.

## Стек

| Слой | Технологии |
|---|---|
| Язык | Java 21 |
| Фреймворк | Spring Boot 4.0, Spring Security 7, Spring Data JPA, Hibernate 7 |
| БД | PostgreSQL 16 |
| Миграции | Flyway |
| JWT | jjwt 0.12.6 |
| Сборка | Maven |
| Фронтенд | Статический HTML/CSS/JS (без фреймворка) |
| Контейнеризация | Docker Compose (только PostgreSQL) |

## Архитектура

```
src/main/java/com/example/gamecalendar/
├── auth/            # регистрация, логин, DTO
├── common/          # ApiError, GlobalExceptionHandler, BusinessException
├── config/          # SecurityConfig, JwtProperties
├── event/           # сущность, репозиторий, сервис, контроллер, DTO
├── reward/          # конфиги наград, клеймы, GameDateService, RewardProperties
├── security/        # JwtService, JwtAuthenticationFilter, UserPrincipal
└── user/            # User, Role, UserRepository, UserService

src/main/resources/
├── application.yml
├── application-local.yml
├── db/migration/    # V1–V4: users, events, rewards, seed
└── static/          # index.html, calendar.html, events.html, rewards.html, css/, js/
```

### Ключевые решения

- **`tstzrange` + GIST-индекс** для проверки пересечений ивентов на уровне PostgreSQL — быстро и атомарно.
- **`UNIQUE (player_id, reward_config_id, claim_date)`** — главная защита от двойного клейма; `saveAndFlush` + обработка `DataIntegrityViolationException` превращает гонку в `409 Conflict`.
- **`claim_date` — `DATE`, а не `TIMESTAMPTZ`** — фиксирует «игровой день» на момент клейма; смена правил сброса не пересчитывает историю.
- **JWT несёт `uid` и `roles`**, `JwtAuthenticationFilter` восстанавливает `UserPrincipal` без похода в БД на каждый запрос.
- **`BusinessException` + `GlobalExceptionHandler`** — единый формат ошибок `ApiError` с кодом (`EVENT_OVERLAP`, `ALREADY_CLAIMED`, `INVALID_CREDENTIALS` и т.д.).
- **Календарь рендерится на клиенте** из `GET /api/events?from=&to=`; даты группируются по локальному поясу пользователя через `Intl.DateTimeFormat`. Бейдж награды показывается только на дне, совпадающем с `gameDate` из `/api/rewards/status`.

## Запуск

### Требования

- JDK 21+
- Maven 3.9+ (или используйте `./mvnw`)
- Docker и Docker Compose

### 1. Поднять БД

```bash
docker compose up -d
```

Проверка, что контейнер здоров:

```bash
docker compose ps
# gamecalendar-db ... Up (healthy) 0.0.0.0:5433->5432/tcp
```

> **Важно:** в `docker-compose.yml` порт проброшен как `5433:5432`, чтобы не конфликтовать с локальным PostgreSQL на `5432`. Если у вас `5432` свободен — можно вернуть стандартный маппинг и поправить `application.yml`.

### 2. Запустить приложение

```bash
./mvnw spring-boot:run "-Dspring-boot.run.profiles=local"
```

В PowerShell кавычки вокруг `-D...` обязательны — иначе PowerShell разобьёт аргумент.

Приложение стартует на `http://localhost:8080`. Flyway применит миграции `V1–V4` автоматически.

### 3. Открыть веб-интерфейс

Перейдите на [http://localhost:8080/](http://localhost:8080/) — откроется страница входа/регистрации.

## Конфигурация

Основные параметры в `application.yml`:

```yaml
app:
  jwt:
    secret: ${JWT_SECRET:change-me-in-prod-min-32-bytes-long-secret-key!}
    ttl: PT24H
    issuer: game-calendar
  reward:
    reset-timezone: Europe/Moscow
    reset-hour: 5
```

В production **обязательно** задайте `JWT_SECRET` через переменную окружения (минимум 32 байта) — дефолтное значение только для локальной разработки.

## API

Все защищённые эндпоинты ожидают `Authorization: Bearer <token>`.

### Аутентификация

| Метод | Путь | Доступ | Описание |
|---|---|---|---|
| `POST` | `/api/auth/register` | публичный | Регистрация, возвращает JWT |
| `POST` | `/api/auth/login` | публичный | Логин, возвращает JWT |

**Пример регистрации:**

```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  --data-binary '{"username":"alice","email":"alice@example.com","password":"password123"}'
```

Ответ `201`:

```json
{
  "userId": "867b3be2-fc43-4c1d-8e0b-6001106c2c4e",
  "username": "alice",
  "role": "PLAYER",
  "token": "eyJhbGciOiJIUzI1NiJ9..."
}
```

### Ивенты

| Метод | Путь | Доступ | Описание |
|---|---|---|---|
| `GET` | `/api/events?from=&to=` | публичный | Список активных ивентов в диапазоне |
| `POST` | `/api/events` | аутентифицированный | Создать ивент |

**Пример создания:**

```bash
curl -X POST http://localhost:8080/api/events \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" \
  --data-binary '{"title":"Raid","startTime":"2026-12-01T19:00:00Z","endTime":"2026-12-01T21:00:00Z","timezone":"Europe/Moscow","eventType":"RAID"}'
```

Ответ `201`:

```json
{
  "id": "765082f2-a0de-48f9-8638-d799acbdddf7",
  "title": "Raid",
  "startTime": "2026-12-01T19:00:00Z",
  "endTime": "2026-12-01T21:00:00Z",
  "timezone": "Europe/Moscow",
  "organizerId": "867b3be2-fc43-4c1d-8e0b-6001106c2c4e",
  "eventType": "RAID",
  "active": true
}
```

При пересечении с существующим ивентом того же организатора — `409 EVENT_OVERLAP`.

### Награды

| Метод | Путь | Доступ | Описание |
|---|---|---|---|
| `GET` | `/api/rewards/status` | аутентифицированный | Статус наград для игрока |
| `POST` | `/api/rewards/{rewardKey}/claim` | аутентифицированный | Забрать награду |

**Пример статуса:**

```json
[
  {
    "rewardKey": "daily_login",
    "rewardType": "currency",
    "amount": 100,
    "canClaim": true,
    "gameDate": "2026-11-30",
    "nextResetAt": "2026-12-01T02:00:00Z"
  }
]
```

Повторный клейм за тот же `gameDate` — `409 ALREADY_CLAIMED`.

### Формат ошибок

Все ошибки возвращаются в едином виде:

```json
{
  "timestamp": "2026-11-30T04:08:02.073Z",
  "status": 409,
  "error": "ALREADY_CLAIMED",
  "message": "Reward already claimed for this game date",
  "path": "/api/rewards/daily_login/claim",
  "details": []
}
```

Коды: `VALIDATION_FAILED`, `EVENT_OVERLAP`, `INVALID_TIME_RANGE`, `REWARD_NOT_FOUND`, `ALREADY_CLAIMED`, `USERNAME_TAKEN`, `EMAIL_TAKEN`, `INVALID_CREDENTIALS`, `USER_DISABLED`, `MALFORMED_JSON`.

## Веб-интерфейс

Четыре страницы в `src/main/resources/static/`:

- `/index.html` — вход и регистрация.
- `/calendar.html` — месячный календарь: сетка 7×N, ивенты цветными чипами по типу (`RAID`, `PVP`, `SEASONAL`, `OTHER`), бейдж ежедневной награды на текущем игровом дне. Навигация по месяцам, ограничение 3 ивентов в ячейке + «ещё N».
- `/events.html` — список и создание ивентов.
- `/rewards.html` — статус наград и кнопка «Забрать».

JWT хранится в `localStorage`, прикладывается к запросам через `js/api.js`. При `401` — редирект на логин.

### Поведение календаря

- **Часовой пояс** — ивенты приходят в UTC, отображаются в поясе пользователя (`Intl.DateTimeFormat().resolvedOptions().timeZone`). Один и тот же ивент может попасть на разные дни для разных зрителей — это ожидаемо.
- **Награды** — бейдж появляется только на дне, совпадающем с `gameDate` (игровой день в поясе сброса, `Europe/Moscow`). Для пользователя в другом поясе «сегодня» может не совпасть с `gameDate`, и бейдж не отобразится — это осознанное ограничение.
- **Многодневные ивенты** — показываются на дне начала (как в Google Calendar для коротких событий). Полные многодневные полосы не реализованы.
- **Кэш наград** — загружается один раз при первом рендере; после клейма на `/rewards.html` бейдж обновится при перезагрузке страницы.

Это демонстрационный интерфейс, не production-фронтенд (см. «Ограничения»).

## Тестирование вручную

После запуска и регистрации (получите `$TOKEN` из ответа):

```bash
# Статус наград
curl -i -s http://localhost:8080/api/rewards/status -H "Authorization: Bearer $TOKEN"

# Создать ивент
curl -i -s -X POST http://localhost:8080/api/events \
  -H "Content-Type: application/json" -H "Authorization: Bearer $TOKEN" \
  --data-binary @event.json

# Забрать награду (первый раз — 200, второй — 409)
curl -i -s -X POST http://localhost:8080/api/rewards/daily_login/claim \
  -H "Authorization: Bearer $TOKEN"
```

В PowerShell используйте `--data-binary "@file.json"` вместо инлайн-JSON: экранирование кавычек в `-d "{\"...\"}"` ломает тело запроса.

### Проверка календаря

1. Создайте 2–3 ивента на разные дни текущего месяца.
2. Откройте `http://localhost:8080/calendar.html` — сетка 7 колонок (пн–вс), сегодняшний день обведён, ивенты окрашены по типу.
3. Заберите награду на `/rewards.html` и вернитесь на календарь — бейдж `🎁 daily_login` сменится на серый `✓ daily_login`.
4. Переключите месяц кнопками «←» / «→» — ивенты запрашиваются заново для нового диапазона.

## Ограничения

Это **учебный/демонстрационный** проект. Осознанно не реализовано:

- **Refresh-токены** — JWT живёт 24 часа и не обновляется.
- **Реальное начисление наград** — клейм фиксируется в `player_reward_claims`, но валюта/предмет никуда не начисляются. Для production нужен outbox-паттерн (событие в `outbox` в той же транзакции + отдельный воркер доставки).
- **Роль `ORGANIZER`** — все регистрируются как `PLAYER`, но `POST /api/events` доступен любому аутентифицированному.
- **Rate limiting** на `/api/auth/login` и `/api/rewards/*/claim`.
- **Повторяющиеся ивенты** (RRULE) — только разовые события.
- **Экспорт в ICS** — не реализован.
- **Тесты** — только `contextLoads`; интеграционные тесты на Testcontainers отсутствуют.
- **Фронтенд** — `localStorage` для токена (в production безопаснее `HttpOnly` cookie + CSRF), нет обработки истечения токена с refresh, нет адаптива/a11y/i18n; календарь не поддерживает создание ивентов по клику на ячейку.
- **Календарь** — награды показываются только на текущем игровом дне (история клеймов сервером не отдаётся); многодневные ивенты отображаются только на дне начала; нет drag-and-drop и создания ивента прямо из ячейки.

## Возможные направления развития

1. Интеграционные тесты (`@SpringBootTest` + Testcontainers) на регистрацию, создание ивента с пересечением, идемпотентный клейм.
2. Refresh-токены и endpoint `/api/auth/refresh`.
3. Outbox-паттерн для начисления наград во внешний инвентарь.
4. Роль `ORGANIZER` и разграничение прав на создание ивентов.
5. Повторяющиеся ивенты через `rrule` и разворачивание в сервисе.
6. Экспорт ивента в `.ics` (библиотека iCal4j).
7. Rate limiting (Bucket4j) на аутентификацию и клеймы.
8. Многодневные полосы в календаре (события, пересекающие полночь).
9. Создание ивента по клику на ячейку календаря (модальное окно).
10. История клеймов наград за прошлые дни (эндпоинт `GET /api/rewards/claims?from=&to=`).
11. Drag-and-drop для переноса ивентов между днями.

## Лицензия

Учебный проект. Лицензия не задана — при публикации добавьте `LICENSE` (например, MIT), если планируете распространять.