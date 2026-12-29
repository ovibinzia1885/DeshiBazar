# DeshiBazar

An online shop for four categories: Panjabi, Panjabi Than Kapor (unstitched fabric sold by the gaj), Wallet and Belt.
Java 21, Spring Boot 3.5, Thymeleaf, Bootstrap 5 and PostgreSQL.

## Run

On this PC (Windows), in the project folder:

```powershell
powershell -ExecutionPolicy Bypass -File scripts\run.ps1
```

This finds a JDK, starts the database and starts the shop. Stop the shop with Ctrl+C.
In VS Code: **Terminal > Run Task > Run app**. With the recommended Java extensions installed, F5 also works.

On any other system with a JDK 21 or newer and Docker:

```bash
docker compose up -d --wait
./mvnw spring-boot:run
```

| Page | Address |
|---|---|
| Shop | http://localhost:8080 |
| Admin panel | http://localhost:8080/admin |

## Accounts created on the first start

| Role | Email | Password |
|---|---|---|
| Admin | admin@deshibazar.local | Admin@12345 |
| Customer | customer@deshibazar.local | Customer@12345 |

Change both passwords on the Profile page before anybody else can reach the shop.

## Database

| Setting | Value | Environment variable |
|---|---|---|
| Address | `jdbc:postgresql://localhost:5434/shopdb` | `DB_URL` |
| User | `shop` | `DB_USERNAME` |
| Password | `shop123` | `DB_PASSWORD` |

- `scripts\db.ps1 start`, `stop` and `status` control the database. It uses Docker when Docker is installed. Otherwise
  it runs a separate PostgreSQL server from the installed program files, with its data in `.localdb`.
- After a restart of the PC, start the database again (`run.ps1` does this itself).
- **`.localdb` holds all shop data.** Do not delete it unless you want to start again from the seed data.
- In pgAdmin: add a server with host `localhost`, port `5434` and the user above.

The tables are created by Flyway from `src/main/resources/db/migration`. To change a table, add a new file such as
`V2__add_brand.sql` and change the entity. Never edit a file that has already run.

## Tests

```powershell
powershell -ExecutionPolicy Bypass -File scripts\verify.ps1
```

This runs `mvnw clean verify`. The tests use H2 in memory, so no PostgreSQL is needed. Stop the shop first if it was
started from the jar file, because Windows locks that file.

## Other settings

| Setting | Default |
|---|---|
| `SERVER_PORT` | 8080 |
| `UPLOAD_DIR` | `uploads` (product images uploaded by the admin; include it in backups) |
| `app.delivery-fee`, `app.free-delivery-from` | 80 and 3000 BDT, in `application.properties` |

## Code

`controller` (pages) > `service` (rules of the shop) > `repository` (database) > `entity` (tables).
`dto` holds forms and what the pages show; `config` holds security, seed data and settings.

To extend it:
- **New product type:** add it to `ProductType`, choose its options there, and add a category row in a new migration.
- **New payment method:** add it to `PaymentMethod`. Every order already stores its method.
