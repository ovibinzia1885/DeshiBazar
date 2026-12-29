# Decisions

## Environment
- **JDK:** no JDK 21 is installed. The build uses the JDK 25 that comes with Android Studio and compiles for Java 21.
- **Database server:** Docker is not installed. PostgreSQL 18 and 19 already run as Windows services on ports 5432 and
  5433, and their passwords are unknown. The project therefore runs its own PostgreSQL 18 server on port **5434**, with
  its data in `.localdb`. The existing services were not changed. PostgreSQL 16 is still what `docker-compose.yml` uses.
- **VS Code extensions** are recommended in `.vscode`, not installed. The "Run app" task works without them.
- **Git author** is a local placeholder, "DeshiBazar Dev".

## Database
- Flyway creates the tables instead of Hibernate, so later changes are versioned and keep existing data.
- Prices, stock and totals are also protected by database constraints. Status and type names are not, so that new ones
  can be added without changing a constraint.
- An order keeps its own copy of name, options, picture and price. It stays correct when a product changes or is deleted.

## Shop rules
- The shop name is DeshiBazar. Prices are in BDT.
- Fabric is priced and stocked per gaj. Price = price per gaj x chosen length. Price filters use the price per gaj.
- Delivery costs 80 BDT and is free from 3,000 BDT.
- Stock is kept per product, not per colour or size.
- A line can have up to 20 pieces. The cart checks stock but does not reserve it; the order takes it.
- Checkout needs an account. A guest cart is kept for the session and merged at login, limited to the stock.
- "Buy now" adds the item and opens checkout with the whole cart.
- If a price changes while the customer is at checkout, the order stops and the customer sees the new total.
- Status order: Pending > Confirmed > Shipped > Delivered. An order can be cancelled until it is delivered, which returns
  the stock. Delivered and Cancelled are final. Customers cannot cancel orders themselves.
- Email is the login name and cannot be changed. Phone numbers must be Bangladeshi mobile numbers.
- After registration the customer signs in; there is no email verification.
- Uploaded images must be JPEG or PNG, up to 5 MB, at most 6 per product. The file content is checked, not its name.
- Seeded product pictures are simple drawings made for this project.
