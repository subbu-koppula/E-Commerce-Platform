# DataValley Store

A local Java 17 and Spring Boot 3.5 college demo. Spring serves the pages and API at **http://localhost:8080/**. MySQL 8 stores the accounts, products, orders and items. Only payment is simulated.

## Windows laptop

1. Extract the ZIP. Open the folder containing `pom.xml` in File Explorer. Type `powershell` in the address bar and press Enter.
2. Install a **JDK 17** (for example Eclipse Temurin 17 with PATH and JAVA_HOME enabled) and **MySQL Community Server 8** with MySQL Workbench. Configure MySQL as a Windows service on port 3306. Open a new PowerShell window after installing. Both `java -version` and `javac -version` should report 17.
3. In Workbench, connect to local MySQL as root, open a query tab and execute the setup SQL below once. Use an unused schema and account name. If you change the password here, change it in the shell as well.

```sql
CREATE DATABASE datavalley_store CHARACTER SET utf8mb4;
CREATE DATABASE datavalley_test CHARACTER SET utf8mb4;
CREATE USER 'dv_student'@'localhost' IDENTIFIED BY 'LocalStore!2864';
GRANT ALL PRIVILEGES ON datavalley_store.* TO 'dv_student'@'localhost';
GRANT ALL PRIVILEGES ON datavalley_test.* TO 'dv_student'@'localhost';
```

4. In PowerShell, in the project folder, run the following. These settings last for this window. Keep it open during the demo. The ZIP includes the built JAR so you can launch offline with Java and MySQL installed.

```powershell
$env:DB_USER = 'dv_student'
$env:DB_PASSWORD = 'LocalStore!2864'
$env:DB_NAME = 'datavalley_store'
$env:JWT_SECRET = [guid]::NewGuid().ToString('N') + [guid]::NewGuid().ToString('N')
java -jar .\target\store-1.0.jar
```

5. Wait for startup, then open **http://localhost:8080/**. Use **Ctrl+C** in PowerShell to stop. Run the last command again to restart. A new signing secret invalidates old sessions, so sign in again if needed.

| Window | Email | Password |
|---|---|---|
| Normal, customer | customer@demo.test | Customer123 |
| Private or InPrivate, admin | admin@demo.test | Admin123 |

Use these disposable examples only on your laptop. The app binds to loopback. No Node, separate web server or Maven installation is needed. The default database host and port are localhost and 3306. Override with `DB_HOST` and `DB_PORT` if needed.

### Build from source in PowerShell

Stop the running app first. Use the same environment settings. The first Maven build needs internet. Choose either the JAR above or the wrapper to run the app.

```powershell
.\mvnw.cmd test
.\mvnw.cmd package
.\mvnw.cmd spring-boot:run
```

The tests use **datavalley_test** even when DB_NAME points to the store. They add test records there. If your copy has no target folder, the package command creates the JAR. To build without a test schema, use `.\mvnw.cmd -DskipTests package`.

### Ubuntu alternative

On Ubuntu 24.04, run `sudo apt update`, then `sudo apt install openjdk-17-jdk mysql-server curl unzip` and `sudo systemctl start mysql`. Run `sudo mysql`, paste the same setup SQL, then type `exit`. From the project folder run

```bash
export DB_USER=dv_student DB_PASSWORD='LocalStore!2864' DB_NAME=datavalley_store
export JWT_SECRET="$(openssl rand -hex 32)"
chmod +x mvnw
./mvnw test
./mvnw package
java -jar target/store-1.0.jar
```

Alternatively use `./mvnw spring-boot:run` after stopping the JAR.

## Rehearse without changing your presentation data

Create a fresh schema in Workbench as root. Pick a new suffix for each run.

```sql
CREATE DATABASE datavalley_practice1 CHARACTER SET utf8mb4;
GRANT ALL PRIVILEGES ON datavalley_practice1.* TO 'dv_student'@'localhost';
```

Stop the app. Set `$env:DB_NAME = 'datavalley_practice1'` (Bash users can run `export DB_NAME=datavalley_practice1`). Restart the JAR and log in in fresh windows. Switch back to `datavalley_store` the same way before presenting. Never erase or reset a database to repeat the demo.

## Three-minute walkthrough

1. **Buy first.** As customer, add Wireless Mouse twice and Keyboard once. Show ₹1,600 + ₹2,500 = **₹4,100**. Leave failure unchecked. Place order and show confirmed receipt **#1042** on fresh data. Return to Store to see 1 mouse and 4 keyboards.
2. **Ship.** Open My orders. In the private window sign in as admin and find the same order. Click Mark shipped. Refresh the customer's page to show SHIPPED. Stock stays at 1 and 4.
3. **Show validation.** Add two more mice and place the order. The error says only one is available. Decrease to one and add a keyboard. The cart should total ₹3,300.
4. **Show rollback.** Check Simulate payment failure and place the order. The cart stays. Refresh admin to verify unchanged stock and one order. Uncheck and retry. Expect a second confirmed order, 0 mice and 3 keyboards. MySQL may skip #1043 because the declined insert used an ID.
5. **Show history.** In admin, edit the mouse to ₹950. Restart the app. Check the new catalog price and the original receipt at ₹800 per mouse and ₹4,100 total.
6. **Optional permissions demo.** Register a second customer and show an empty history. Disable that customer in admin and refresh the customer page. Enable the account again to allow login.

## Explain the code

- `src/main/java/store/StoreApplication.java` starts Spring Boot. `DemoData.java` seeds an empty store once. Hibernate creates and updates the four tables.
- `AuthController` uses BCrypt and issues a two-hour JWT. `SecurityConfig` checks the token, live account status and role on protected requests.
- `OrderService.checkout` combines duplicate lines, locks products by ascending ID, calculates totals from MySQL and saves a pending order with purchase prices. A decline throws an exception and rolls back. Approval confirms and reduces stock in one transaction.
- `OrderController` handles receipts, history and shipping. `AdminController` manages products and customers. Product versions catch stale edits. Removal hides a product and keeps its order items.
- `src/main/resources/static` holds HTML, local Bootstrap, SVGs and plain JavaScript. Fetch sends the Bearer token. The tab stores the login and customer cart in sessionStorage.
- `src/test/java/store/CheckoutTest.java` runs three MySQL integration tests. `application.properties` reads configuration from the shell.

## Read-only demo queries

Select the schema you are demonstrating. Hibernate's generated foreign key names combine the field and ID names, such as user_user_id.

```sql
USE datavalley_store;

SELECT o.order_id, u.email, o.status, o.total_amount, o.created_at
FROM store_orders o JOIN users u ON u.user_id = o.user_user_id
ORDER BY o.order_id DESC;

SELECT i.order_order_id AS order_id, p.title, i.quantity, i.unit_price,
       i.quantity * i.unit_price AS line_total
FROM order_items i JOIN products p ON p.product_id = i.product_product_id
ORDER BY i.order_order_id, i.item_id;

SELECT product_id, title, price, stock_qty, active
FROM products ORDER BY product_id;
```

## Verification and troubleshooting

Tested on Linux with JDK 17, MySQL 8 and Chromium. All three Maven tests passed. The browser walkthrough passed including restart, shipping, insufficient stock, decline, retry and historical prices. Also checked registration, separate histories, cart refresh and removal, product add/edit/removal, stale edits, enable/disable, rejected admin changes, missing login (401), customer shipping (403), invalid quantities (400) and duplicate stock requests (409). Windows commands were not run here.

If startup fails, check that the MySQL service is running, the selected schema has been created and the environment variables are set in the same terminal. For a port 8080 conflict, stop the previous app. If the first order number differs, use a fresh rehearsal schema and run the successful checkout first.
