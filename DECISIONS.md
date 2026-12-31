# Decisions

## Environment
- **JDK:** the build uses the JDK 25 that comes with Android Studio and targets Java 25. JDK 21 is not installed.
- **Database server:** Docker is not installed. PostgreSQL 18 and 19 already run as Windows services on ports 5432 and
  5433, and their passwords are unknown. The project therefore runs its own PostgreSQL 18 server on port **5434**, with
  its data in `.localdb`. The existing services were not changed. PostgreSQL 16 is still what `docker-compose.yml` uses.
- **Node.js:** the build downloads its own copy into `frontend/node`, so nothing is installed on the PC.
- **VS Code** does not run the frontend build in the background ("m2e ignore" in `pom.xml`). It would reinstall the
  packages while somebody is working. `run.ps1` and `verify.ps1` do run it.
- **Git author** is a local placeholder, "DeshiBazar Dev".

## Structure (version 2)
- The React app and the backend are one program at one address. This keeps the login in a session cookie, protected
  against CSRF, and needs no tokens in the browser.
- Thymeleaf and Bootstrap were removed.
- Flyway creates the tables instead of Hibernate, so later changes are versioned and keep existing data.
- Prices, stock and totals are also protected by database constraints.
- An order keeps its own copy of name, options, picture and price. It stays correct when a product changes or is deleted.

## Products
- **Stock is kept per colour and size.** The update divided the old stock evenly over the colours and sizes of each
  product; the total did not change. Please correct the numbers to the real stock in the admin panel.
- Only colours that are in stock are shown. This is the same for all categories, also wallets.
- **Sizes:** panjabi S (38), M (40), L (42), XL (44), XXL (46); the number is the chest in inches. Belts use the waist.
- **Types** (Normal, Occasion, Holud, Madrasa Student, Cotton, Silk, ...) are data, changed in the admin panel. The menus
  show types that have a product. Products from version 1 got a type by their name.
- **Than kapor for one panjabi or one formal shirt:** the customer chooses what to make and a body size, and the shop
  chooses the length, or the next longer length on offer. Panjabi: S and M 2.5 gaj, L and XL 3 gaj, XXL 3.5 gaj. Shirt: S
  and M 2 gaj, L 2.25 gaj, XL and XXL 2.5 gaj. The category is now called "Than Kapor", because it is also for shirts. These are usual values for cloth of normal width; a tailor
  may need more for narrow cloth. The customer can still choose a length.
- Fabric is priced and stocked per gaj. Price = price per gaj x chosen length.
- **The slider** always shows exactly 2 whole cards. It mixes featured panjabi, wallets and bags, up to 4 of each. It can
  be paused.
- **Bag** is a new category, because the slider should show bags. Its 4 products and the 2 shirt cloths are samples with
  drawings and invented prices.
- **Search** finds parts of words in any order, in name, type, category, description and colours in stock.
- **Every page of products has 8 products**, in two lines of 4 on a laptop and 2 per line on a phone. The number is fixed.
  The home page shows the newest 8 of each category, then all products with page numbers.
- **No scroll bars** in the lists of products. The slider moves with its arrows, by itself, or with a finger.
- **Zoom:** the picture on the product page goes from 100% to 300% in steps of 50%, with buttons, a double click or two
  fingers. A bigger picture can be dragged. More than 300% would only show a blurred picture.
- **360° view:** 8 to 36 pictures taken around the product, which change while the customer drags left or right. It works
  with photos of a phone, and needs no 3D model. It turns left and right only; up and down would need many more photos.
  A product has one 360° view, in one colour.
- The 39 sample products have 24 rendered pictures each, in `static/images/spin` (22 MB). They are examples like the
  drawings, and leave a product when its first real photo is added.
- **Pictures** are saved as 1000 x 1250 JPEG (4:5). A photo with nearly this shape is cropped by up to 12%. Any other photo
  stays complete, and the colours of its edges continue into the free space. The seeded pictures are drawings; they
  disappear from a product when its first real photo is added.

## Orders and payment
- **Delivery** costs 70 BDT for the district Dhaka and 150 BDT for all others. Both can be changed. The free delivery of
  version 1 was removed, because the new rule does not mention it.
- **Than kapor goes by courier:** when the cart has than kapor, the customer chooses a courier, and its charge (inside or
  outside Dhaka) is the delivery charge of the whole order. Orders without than kapor keep the normal charge. Without an
  active courier the normal charge is used for all. The order keeps the name of the courier.
- **First courier charges** are for up to 1 kg, December 2026: Pathao 80/140 and Paperfly 70/130 from their own pages,
  Steadfast 75/135 from an article. No charge was found for RedX, so it is not in the list. Weight is not calculated.
- **Online charge** is a percentage for bKash, Nagad and card, rounded to whole taka. It starts at 0, because no rate was
  given. Cash on Delivery never has it.
- **bKash and Nagad:** the customer sends the money and writes the transaction ID. The admin compares it with the real
  account and marks it as paid; only then can the order be confirmed. The shop cannot check it by itself. Both
  methods are off until the admin enters a number.
- **Bank card** is a test page. It never asks for card data. Real payments need a contract with a payment company.
- A price, stock or charge that changes during checkout stops the order, and the customer sees the new total.
- The cart checks stock but does not reserve it; the order takes it. An order can be cancelled by the admin until it is
  delivered, which returns the stock and marks a paid order as "refund due".
- Status order: Pending > Confirmed > Shipped > Delivered. Delivered and Cancelled are final.
- Checkout needs an account. A guest cart is kept for the session and merged at login.

## Accounts
- Required: name, username, phone and password. The email address is optional. For an order: delivery address and payment
  method, which the customer must choose.
- Login works with username, email or phone number. Usernames are lower case. Phone numbers must be Bangladeshi mobile
  numbers and belong to one account only.
- **Google:** an account with the same email is linked, and its old password is removed, because the shop never checked who
  registered that email. An admin account can never be used with Google.
- A customer can save several addresses.

## Reviews, complaints and returns
- Only a customer who received the product can review it, once, and can change the review later. The admin can delete it.
- A complaint is possible for every own order; a return only after delivery. Approving a return does not change the stock,
  because somebody must first look at the product.

## AI Review
- Claude chooses only among products that the shop found, so it cannot invent one. It is off until `AI_ENABLED=true`.
- Without AI, or after the hourly limit, the shop's own ranking answers: match with the text, rating, sales and discount.
  The page always says which of the two has chosen.

## Security
- Limits are kept in memory. They start again when the shop starts, and would have to be shared if it ever runs on more than
  one server.
- A login is blocked per name and visitor, not per name alone. Otherwise a stranger could lock out a customer.
- The shop listens only on this PC until `SERVER_ADDRESS` is changed, because the seeded passwords are in the README.
