# coffee-hub-api

Spring Boot 4 REST API for Coffee Hub (Java 21, Spring Security, Spring Data JPA, PostgreSQL, Flyway).

## Setup
1. Create a PostgreSQL database `coffee_hub` and a user for it.
2. Copy `.env.example` to `.env` and fill in the credentials (`.env` is git-ignored).
3. Run:
   ```bash
   ./mvnw spring-boot:run
   ```
   The API listens on http://localhost:8080. Check `GET /api/v1/health`.

### Database and dev login
- Flyway creates the Organisation tables (`V1__create_organisation_tables.sql`). After the 2026-12-20 redesign the
  old V1-V3 migrations are gone, so empty your local `coffee_hub` database once (drop and re-create it, or
  `DROP SCHEMA public CASCADE; CREATE SCHEMA public;`) before the first start.
- Dev login: put `SPRING_PROFILES_ACTIVE=dev`, `COFFEEHUB_DEV_OWNER_USERNAME` and `COFFEEHUB_DEV_OWNER_PASSWORD`
  (fake values) in `.env`. On start the dev seed creates branches `DT-01` and `RS-01`, the OWNER employee `EMP001`
  and its login. It is skipped if the username already exists.
- Sign in with `POST /api/v1/auth/login` and `{ "username": "...", "password": "..." }`
  (contract: `docs/features/04-organisation/api-contract.md`).

## Tests
```bash
./mvnw test
```

## Project structure
Package by **layer** (same layout as our earlier sale-management project). Each package has a `package-info.java` saying what belongs there.

```
src/main/java/com/coffeehub/
├── CoffeeHubApiApplication.java
├── config/                  # Spring config: Clock, SecurityConfig (moves to security/ in Feature 1), Jackson, web MVC
├── constant/                # ApiUrlConstant (all API paths + public URL lists), per-feature constants
├── controller/              # @RestController per feature: HealthController, MenuItemController, ...
├── dto/                     # response classes (Lombok): HealthResponse, MenuItemResponse, PageResponse<T>
├── vo/                      # request classes with Bean Validation, one sub-package per feature
│   └── menuitem/            #   e.g. MenuItemRequest
├── enumeration/             # shared enums: ComponentStatus, OrderStatus, ...
├── exception/               # GlobalExceptionHandler (error form of ApiResponse) + business exceptions
├── model/                   # JPA entities; sub-package per aggregate when it has several (model/order/)
├── repository/              # Spring Data JPA interfaces; sub-packages mirror model/
├── security/                # Feature 1: JWT, httpOnly auth cookie, auth filter, current user, Google sign-in
├── service/                 # service interfaces: HealthService, MenuItemService, ...
│   └── impl/
│       └── health/          # implementations, one sub-package per feature: HealthServiceImpl
├── specification/           # JPA Specifications for list/search endpoints
│   └── filter/              # query-parameter filter objects (MenuItemRequestFilter)
└── util/                    # small stateless helpers

src/main/resources/
├── application.properties   # no secrets; values from env vars / .env
└── db/migration/            # Flyway V<n>__<description>.sql (database-developer only)

src/test/java/com/coffeehub/ # mirrors main: controller/ (@WebMvcTest), service/impl/<feature>/ (unit tests)
```

Naming for a feature, e.g. menu items:
`MenuItemController` → `MenuItemService` / `service/impl/menuitem/MenuItemServiceImpl` → `MenuItemRepository` → `model/MenuItem`,
with `vo/menuitem/MenuItemRequest`, `dto/MenuItemResponse`, `specification/MenuItemSpecification`, `specification/filter/MenuItemRequestFilter`.

Rules (kept from the approved conventions in `CLAUDE.md`):
- Calls go one way: `controller → service → repository`. Controllers never touch repositories or entities.
- DTOs (`dto`) and request objects (`vo`) are Lombok classes written to match `api-contract.md`; a DTO never extends an entity.
- Every response is `ApiResponse<T>` (`{ status, message, timestamp, data }`); errors go through the one `GlobalExceptionHandler` in the same shape.
- API paths are `/api/v1/<plural>` and are declared in `ApiUrlConstant`.
- Lombok (approved 2026-12-13) keeps classes short: entities use `@Getter` `@Setter` `@NoArgsConstructor` (no setters on `id`/audit fields; never `@Data`, `@ToString` or `@EqualsAndHashCode` on entities); Spring beans use `@RequiredArgsConstructor`; logging uses `@Slf4j`. DTOs, requests and list filters are classes, never records (owner's choice 2026-12-20 and 2026-12-24). Settings in `lombok.config`.
- No shared base-service library unless approved first.
