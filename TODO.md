# To do

## Needs the owner of the shop
- **Google sign-in:** create the client and set the two values (README). It was tested with a simulated Google only.
- **AI Review:** sign in or set a key, then `AI_ENABLED=true` (README). A real answer from Claude was not tested.
- **bKash and Nagad numbers** in the admin panel, under Charges & payment.
- **Courier charges** for than kapor: compare them with your own contract, in the admin panel under Charges & payment.
- **Real card payment:** a contract with a payment company such as SSLCommerz, then its connection must be built.
- **Real stock** per colour and size, and real product photos, also for the 360° view.

## Before the shop goes online
- Set `CARD_TEST_MODE=false`. While it is on, anybody can mark their own card order as paid.
- Change the two seeded passwords and the database password.
- Use HTTPS with `SECURE_COOKIES=true`, and `FORWARD_HEADERS=native` behind a web server.
- Let somebody with experience check the security of the server itself.
- Delete the sample products, and the sample customer "rahim" if it is not needed.
- Add "forgot password". A customer without an email can only be helped by phone.
- Make regular backups of the database and of the `uploads` folder.

## Not done or not checked
- **Docker:** not installed on this PC, so `docker-compose.yml` was never started. The app was checked on PostgreSQL 18.
- **Java:** the project targets Java 25 and uses the JDK 25 bundled with Android Studio.
- **Flyway warning:** at start Flyway says it was not tested with PostgreSQL 18. The migrations ran without errors.
- A card order that is never paid holds its stock until the admin cancels it.
- Pictures of deleted or replaced products stay in the `uploads` folder.

## Good next features
- Order messages by SMS or email, and cancelling by the customer
- Wish list and vouchers
- Pages in Bangla
