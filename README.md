# SportNutrition API — Практичні заняття 2.3 та 2.5

Spring Boot REST API магазину спортивного харчування (`Supplement` + `Brand`) на **PostgreSQL 16** із міграціями **Liquibase**, пагінацією й сортуванням, повнотекстовим пошуком (**tsvector / GIN / ts_rank**), фільтрацією, SQL VIEW, збереженою функцією та тестами **`@DataJpaTest` + Testcontainers**.

## Стек

- Java 21, Spring Boot 3.4.1
- Spring Data JPA / Hibernate (`ddl-auto: validate`)
- PostgreSQL 16 (`postgres:16-alpine`), Docker Compose
- Liquibase (`src/main/resources/db/changelog/`)
- Testcontainers (`postgres:16-alpine`), JUnit 5, Mockito, MockMvc

## Що реалізовано

1. **Збереження архітектурної межі (DIP)**:
   - Доменний інтерфейс `SupplementRepository` лишився контрактом для сервісу;
   - `SupplementJpaRepository` + адаптер `JpaSupplementRepositoryAdapter` (`@Primary`) підключають PostgreSQL без переписування бізнес-логіки сервісу/контролера;
   - Стара реалізація `InMemorySupplementRepository` і `SupplementSeeder` збережені під `@Profile("inmemory")`.
2. **Модель JPA та усунення N+1**:
   - `Brand` (`brands`) і `Supplement` (`supplements`) зі зв'язком `@ManyToOne(fetch = FetchType.LAZY)`;
   - У `SupplementJpaRepository` методи переліку/фільтру/деталей використовують `@EntityGraph(attributePaths = { "brand" })`, що замінює `1 + N` запитів одним `LEFT JOIN brands`.
3. **Міграції Liquibase**:
   - `001-create-schema.yaml` — таблиці `brands` і `supplements` (FK `fk_supplements_brand`);
   - `002-seed-supplements.yaml` — 6 брендів і 25 стартових добавок + зсув sequence (`ALTER TABLE ... RESTART WITH`);
   - `003-add-fulltext-search.yaml` — колонка `search_vector` (`tsvector`, у `@Entity` не мапиться), початкове заповнення з вагами `A/B/C` (`setweight` + `'simple'`), GIN-індекс і тригер `BEFORE INSERT OR UPDATE`;
   - `004-create-view-and-function.yaml` — SQL VIEW `supplements_discounted` (знижка 15% від 800 грн) та збережена функція `count_supplements_by_category`.
4. **Ендпоінти**:
   - `GET /api/supplements/page?page=&size=&sort=&category=&brand=` — `PageDto<SupplementCardDto>` (`content`, `page`, `size`, `totalElements`, `totalPages`), опційні фільтри через `LIKE CAST(:pattern AS string)`;
   - `GET /api/supplements/search?q=...` — нативний повнотекстовий пошук `@@ plainto_tsquery('simple', :q)` із сортуванням `ORDER BY ts_rank(...) DESC, id`;
   - `GET /api/supplements/discounted?page=&size=&sort=` — пагіноване читання з SQL VIEW `supplements_discounted`;
   - `GET /api/supplements/count?category=...` — виклик збереженої функції PostgreSQL `count_supplements_by_category`;
   - CRUD `/api/supplements`, `/api/supplements/{id}` + глобальний `GlobalExceptionHandler` (`ErrorResponse`).

## Запуск

### 1. Підняти PostgreSQL у Docker

```bash
docker compose up -d
```

### 2. Запустити застосунок

```bash
./mvnw spring-boot:run
```

(Або в режимі без БД: `./mvnw spring-boot:run -Dspring-boot.run.profiles=inmemory`.)

### 3. Запустити тести (потрібен запущений Docker та JDK 21)

У `pom.xml` у `maven-surefire-plugin` вимкнено Ryuk (`TESTCONTAINERS_RYUK_DISABLED=true`) для сумісності з Rancher Desktop / Windows.

macOS / Linux:

```bash
JAVA_HOME=$(/usr/libexec/java_home -v 21) ./mvnw test
```

Windows (PowerShell):

```powershell
$env:JAVA_HOME = "C:\path\to\jdk-21"
.\mvnw.cmd test
```

## Тестове покриття

- `SupplementRepositoryDataJpaTest` (`@DataJpaTest` + `@AutoConfigureTestDatabase(replace = NONE)` + `@Testcontainers`):
  - пагінація й сортування (25 записів, `size=10` → 10 у вмісті, `totalElements=25`, `totalPages=3`);
  - повнотекстовий пошук: знаходить за цілим словом, а не підрядком; звужує результат при кількох словах; ранжує релевантніший запис вище (`ts_rank`);
  - фільтр за категорією та брендом (`LIKE CAST(... AS string)`);
  - перевірка усунення N+1: `findAllWithoutEntityGraph` виконує `>= 4` SQL-запити (`1 + N`), а `findAll(Pageable)` з `@EntityGraph(attributePaths = { "brand" })` — `<= 2` (список із `LEFT JOIN` + count);
  - перевірка VIEW `supplements_discounted` і функції `count_supplements_by_category`.
- `SupplementPostgresIntegrationTest` та `SportnutritionApplicationTests` (`@SpringBootTest` + singleton `postgres:16-alpine`): end-to-end CRUD, `/page`, `/search`, фільтр та перевірка міграцій Liquibase + `ddl-auto: validate`.
- `SupplementServiceImplTest` (Mockito) та `SupplementControllerTest` (`@WebMvcTest` + `MockMvc`).

Приклади запитів наведено у [requests.md](requests.md).
