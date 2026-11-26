# Inventory Manager

Інформаційна система обліку складських запасів з прогнозуванням попиту та рекомендаціями поповнення.

- **Бекенд:** Java 17, Spring Boot 3.2, Spring Security (JWT), Spring Data JPA, MySQL, Liquibase, MapStruct, Apache POI, Dropbox API, OpenAPI.
- **Фронтенд:** React 18, TypeScript, Vite, Recharts.
- **Тести:** JUnit 5, Mockito, Testcontainers (MySQL), Spring MockMvc, Vitest, React Testing Library, JaCoCo.

## Інтелектуальний модуль

Пакет `project.inventorymanager.forecasting` (чиста Java, без зовнішніх бібліотек):

1. **Класифікація попиту** (`DemandClassifier`) — за середнім інтервалом між попитом (ADI) і квадратом коефіцієнта варіації обсягів (CV²): регулярний, нестабільний, переривчастий, нерегулярний.
2. **Моделі прогнозу** — ковзне середнє (SMA), просте експоненційне згладжування (SES), метод Кростона, метод Синтетоса–Бойлана (SBA).
3. **Адаптивний вибір моделі** (`ModelSelector`) — клас попиту визначає набір моделей-кандидатів; кожна модель з кожним значенням α із сітки перевіряється ковзним прогнозом на останніх місяцях історії; обирається модель з найменшою MAE.
4. **Рекомендації поповнення** (`ReplenishmentCalculator`) — страховий запас SS = z·σ·√L, точка перезамовлення ROP = d·L + SS, замовлення до рівня ROP + d·R.
5. **Оцінка точності** (`ForecastEvaluator`) — порівняння адаптивного вибору з SES (α = 0,2) і наївним прогнозом на прихованих останніх місяцях (rolling origin), метрики MAE, MASE, зміщення.

Параметри — `forecast.*` в `src/main/resources/application.properties`.

## API

| Метод | Шлях | Роль | Опис |
|---|---|---|---|
| POST | `/auth/login` | — | отримати JWT |
| GET | `/forecast/{productId}` | EMPLOYEE | історія попиту за 24 міс., клас попиту, обрана модель, прогноз на 3 міс. |
| GET | `/replenishment/recommendations?onlyReorderNeeded=false` | EMPLOYEE | страховий запас, точка перезамовлення, кількість до замовлення для кожного товару |
| GET | `/analytics/forecast-accuracy` | EMPLOYEE | порівняння точності методів прогнозування |
| POST | `/admin/demo-data?seed=42&products=50&months=24` | ADMIN | згенерувати синтетичну історію продажів |

Повний перелік ендпоінтів — Swagger UI: `http://localhost:8080/swagger-ui/index.html`.

## Демо-запуск в Docker (одна команда)

Потрібен запущений Docker Desktop і JDK 17/21.

```bash
./demo-up.sh
```

Скрипт збирає бекенд, піднімає MySQL + бекенд + вебінтерфейс (`docker-compose.demo.yml`), створює демо-адміністратора і генерує ті самі дані, що в дипломі (`seed=42`, 50 товарів, 24 місяці).

- Вебінтерфейс: http://localhost:3000
- Swagger: http://localhost:8080/swagger-ui/index.html
- Логін — `DEMO_USER_EMAIL`, пароль — `DEMO_USER_PASSWORD` у файлі `.env.demo` (створюється локально, у git не потрапляє)
- Зупинити: `docker compose -f docker-compose.demo.yml down` (з `-v` — видалити дані)

## Запуск

### 1. Змінні середовища

Створіть `.env` у корені проєкту (файл у `.gitignore`, не комітьте його):

```
MYSQLDB_DATABASE=inventory
MYSQLDB_USER=root
MYSQLDB_ROOT_PASSWORD=<пароль>
MYSQLDB_LOCAL_PORT=3307
MYSQLDB_DOCKER_PORT=3306
SPRING_LOCAL_PORT=8080
SPRING_DOCKER_PORT=8080
DEBUG_PORT=5005
JWT_SECRET=<випадковий рядок, мін. 32 символи>
JWT_EXPIRATION=86400000
FILE_SAVE_DIRECTORY=<шлях для Excel-звітів>
DROPBOX_APP_KEY=<ключ застосунку>
DROPBOX_APP_SECRET=<секрет застосунку>
DROPBOX_APP_REFRESH_TOKEN=<refresh token>
```

Отримання refresh token для Dropbox:

1. Відкрийте `https://www.dropbox.com/oauth2/authorize?client_id=<APP_KEY>&response_type=code&token_access_type=offline` і скопіюйте код.
2. Обміняйте код на токен:
   ```
   curl https://api.dropbox.com/oauth2/token \
      -d code=<APP_CODE> \
      -d grant_type=authorization_code \
      -u <APP_KEY>:<APP_SECRET>
   ```

### 2. Бекенд

```
docker compose up -d db
./mvnw spring-boot:run
```

Облікові записи для входу створюються міграцією Liquibase (`db/changelog/changes/insert/insert-two-user-to-table.yaml`).

### 3. Демо-дані

Увійдіть як адміністратор (`POST /auth/login`) і викличте `POST /admin/demo-data` з токеном. Будуть створені категорія «Автозапчастини (демо)», «Демо-склад», 50 товарів і 24 місяці відвантажень. Однаковий `seed` завжди дає однакові дані.

### 4. Фронтенд

```
cd frontend
npm install
npm run dev
```

Інтерфейс: `http://localhost:5173`. Запити `/api/*` проксіюються на `http://localhost:8080` (інша адреса — змінна `BACKEND_URL`).

## Тести

```
./run-tests.sh                # усе разом, логи в test-logs/
./mvnw verify                 # бекенд: тести, checkstyle, звіт JaCoCo у target/site/jacoco
cd frontend && npm test       # фронтенд
cd frontend && npm run test:coverage
```

Інтеграційні тести використовують Testcontainers — потрібен запущений Docker.
