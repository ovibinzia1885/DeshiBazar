# To do

## Not done or not checked
- **Docker:** not installed on this PC, so `docker-compose.yml` was never started. The app was checked on PostgreSQL 18.
- **Java 21:** not installed. The build and tests ran on JDK 25, compiled for Java 21.
- **Flyway warning:** at start Flyway says it was not tested with PostgreSQL 18. The migration ran without errors.
- **F5 in VS Code** was not tried, because the Java extensions are not installed.
- Pictures of deleted or replaced products stay in the `uploads` folder.

## Before the shop goes online
- Change the two seeded passwords and the database password.
- Use HTTPS, and set `server.servlet.session.cookie.secure=true`.
- Limit repeated wrong logins, and add "forgot password" and email verification.
- Make regular backups of the database and of the `uploads` folder.

## Good next features
- Online payment (bKash, Nagad, cards)
- Stock per size and colour
- Order messages by SMS or email, and cancelling by the customer
- Reviews, wish list, vouchers, and delivery fees per district
- Real product photos, and pages in Bangla
