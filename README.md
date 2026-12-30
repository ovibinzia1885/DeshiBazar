# DeshiBazar

An online shop for four categories: Panjabi, Panjabi Than Kapor (unstitched fabric sold by the gaj), Wallet and Belt.

- **Frontend:** React, TypeScript, Vite, Base UI and Tailwind CSS, in `frontend`
- **Backend:** Java 21, Spring Boot 3.5 and PostgreSQL

## Run

On this PC (Windows), in the project folder:

```powershell
powershell -ExecutionPolicy Bypass -File scripts\run.ps1
```

This finds a JDK, starts the database, builds the frontend and starts the shop. Stop the shop with Ctrl+C.
In VS Code: **Terminal > Run Task > Run app**.

On any other system with a JDK 21 or newer and Docker:

```bash
docker compose up -d --wait
./mvnw spring-boot:run
```

| Page | Address |
|---|---|
| Shop | http://localhost:8080 |
| Admin panel | http://localhost:8080/admin |

The build downloads its own Node.js into `frontend/node`. Node.js does not have to be installed.

### Change the frontend and see it at once

Keep the shop running, and in a second terminal run:

```powershell
cd frontend; npm run dev
```

Then open http://localhost:5173. This needs an installed Node.js.

## Accounts created on the first start

| Role | Username | Email | Password |
|---|---|---|---|
| Admin | admin | admin@deshibazar.local | Admin@12345 |
| Customer | rahim | customer@deshibazar.local | Customer@12345 |

Everybody can sign in with username, email or phone number. Change both passwords on the Profile page before anybody
else can reach the shop.

## Daily work in the admin panel

| To do | Where |
|---|---|
| Upload product pictures | Products > Edit > **Upload pictures**, then **Save product** |
| Add a colour or size, change the stock | Products > Edit |
| Add a type, such as a new kind of panjabi | Product types. It appears in the menu when it has a product. |
| Choose the panjabi in the slider | Products > Edit > **Show on the home page and in the slider** |
| Change delivery and online charges, set the bKash and Nagad numbers | Charges & payment |
| Check a bKash or Nagad payment | Orders > the order. Compare the transaction ID with your own bKash or Nagad account. |
| Answer complaints and returns | Complaints & returns |

Any photo works, also straight from a phone, up to 15 MB each and 8 per product. The shop turns it upright and fits it
into the 4:5 frame. For the best result, take the photo upright with some space around the product.

## Settings

Set these as environment variables before the shop starts.

| Setting | Default | Meaning |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5434/shopdb` | Database |
| `DB_USERNAME`, `DB_PASSWORD` | `shop`, `shop123` | Database login |
| `SERVER_PORT` | 8080 | |
| `UPLOAD_DIR` | `uploads` | Uploaded pictures. Include this folder in backups. |
| `CARD_TEST_MODE` | `true` | Card payment is only a test page. **Set it to `false` before the shop goes online.** |
| `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET` | empty | Google sign-in. The button is hidden while they are empty. |
| `AI_ENABLED` | `false` | Lets Claude choose on the AI Review page |
| `AI_MODEL` | `claude-opus-5-6` | |

### Google sign-in

1. In the Google Cloud Console, create an OAuth client of the type "Web application".
2. Add the redirect address `http://localhost:8080/login/oauth2/code/google`, and the same with your own domain later.
3. Set `GOOGLE_CLIENT_ID` and `GOOGLE_CLIENT_SECRET`, then start the shop again.

### AI Review

Without AI the page uses the shop's own ranking and says so. To let Claude choose:

```bash
ant auth login   # or set ANTHROPIC_API_KEY, ant CLI: https://platform.claude.com/docs/en/cli-sdks-libraries/cli/quickstart
```

Then set `AI_ENABLED=true` and start the shop again. Every question costs a little money. The shop allows 10 questions per
visitor and 200 in total per hour, and uses its own ranking after that.

## Database

- `scripts\db.ps1 start`, `stop` and `status` control the database. It uses Docker when Docker is installed. Otherwise
  it runs a separate PostgreSQL server from the installed program files, with its data in `.localdb`.
- After a restart of the PC, start the database again (`run.ps1` does this itself).
- **`.localdb` holds all shop data.** Do not delete it unless you want to start again from the seed data.
- In pgAdmin: add a server with host `localhost`, port `5434` and the user above.

The tables are created by Flyway from `src/main/resources/db/migration`. To change a table, add a new file such as
`V3__add_brand.sql` and change the entity. Never edit a file that has already run.

## Tests

```powershell
powershell -ExecutionPolicy Bypass -File scripts\verify.ps1
```

This runs `mvnw clean verify`, including the type check and build of the frontend. The tests use H2 in memory, so no
PostgreSQL is needed. Stop the shop first if it was started from the jar file, because Windows locks that file.
Add `-DskipFrontend=true` to `mvnw` to leave out the frontend.

## Code

Backend: `controller` (JSON under `/api`) > `service` (rules of the shop) > `repository` (database) > `entity` (tables).
`dto` holds what goes in and out; `config` holds security, seed data and settings.

Frontend, in `frontend/src`: `pages` (shop), `admin` (admin panel), `components` (shared parts; `ui.tsx` has the buttons,
fields and dialogs), `lib` (calls to the backend and formats).

To extend it:
- **New type in a category, new colour, new size:** use the admin panel, no code needed.
- **New category:** add a row to `categories` in a new migration. Only a new way of selling needs a new `ProductType`.
- **Real card payment:** replace `CardTestPage.tsx` and `OrderService.finishTestCardPayment` with the pages and the
  server check of the payment company. See `TODO.md`.
