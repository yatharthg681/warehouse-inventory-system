Warehouse Inventory and Stock Movement System
A full-stack warehouse inventory management application for maintaining item and warehouse records, recording stock receipts and issues, transferring stock between warehouses, and viewing current inventory balances and summary information.
Technology Stack
Layer	Technologies
Frontend	Angular 22, TypeScript, Angular Router, Reactive Forms, HttpClient, Bootstrap 5, RxJS
Backend	Java 21, Spring Boot 3.5.16, Spring Web, Spring Data JPA, Jakarta Validation, Maven
Database	MySQL, InnoDB
Testing	Spring Boot Test, JUnit-based tests, H2 (backend test dependency)
Team Members
- Yatharth Gupta
- Yomy Jain
- Yogitha R Reddy
- Sumanth GM
Project Structure
warehouse-inventory-system/
├── backend/
│   ├── .mvn/wrapper/                 # Maven wrapper configuration
│   ├── mvnw                          # Maven wrapper (Linux/macOS)
│   ├── mvnw.cmd                      # Maven wrapper (Windows)
│   ├── pom.xml                       # Backend dependencies and build configuration
│   └── src/
│       ├── main/java/com/warehouse/inventory/
│       │   ├── config/               # CORS configuration
│       │   ├── controller/           # REST API controllers
│       │   ├── dto/                  # API DTOs and request/response models
│       │   ├── entity/               # JPA entities and transfer status
│       │   ├── exception/            # Application exceptions and global handler
│       │   ├── repository/           # Spring Data repositories
│       │   └── service/               # Business logic and inventory calculations
│       ├── main/resources/
│       │   └── application.properties
│       └── test/                     # Backend tests and test configuration
├── database/
│   ├── schema.sql                    # MySQL database and table definitions
│   └── sample-data.sql               # Sample-data placeholder (see note below)
├── frontend/
│   ├── public/
│   ├── src/app/
│   │   ├── core/                     # Models and API services
│   │   ├── features/                 # Dashboard, items, warehouses and movements
│   │   └── shared/                   # Shared UI components
│   ├── angular.json
│   ├── package.json
│   └── package-lock.json
└── postman/
    └── .gitkeep                      # Collection file is not currently included
Prerequisites
Install the following before running the application:
- Java Development Kit (JDK) 21
- MySQL Server (and MySQL Workbench, if you prefer a graphical SQL client)
- Node.js and npm (use a version compatible with the installed Angular CLI/dependencies)
- A web browser
The backend includes Maven Wrapper scripts, so a separate Maven installation is not required.
Setup and Run
1. Create the database
1. Start your MySQL server.
2. Open MySQL Workbench or a MySQL command-line client.
3. Open and execute database/schema.sql.
The schema script creates the warehouse_db database and the following five tables: item, warehouse, stock_receipt, stock_issue, and stock_transfer.

For example, from a terminal where the MySQL client is available:
mysql -u root -p < database/schema.sql
database/sample-data.sql is currently only a placeholder and does not insert records. Add valid INSERT statements before importing it if sample records are required. The application can start with an empty database, but the dashboard and inventory screens will not show meaningful stock data until records are created.
2. Configure the backend database connection
Open backend/src/main/resources/application.properties. The checked-in configuration uses environment-variable placeholders:
spring.datasource.url=jdbc:mysql://localhost:3306/warehouse_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
spring.datasource.username=${DB_USERNAME:root}
spring.datasource.password=${DB_PASSWORD:YOUR_MYSQL_PASSWORD}
server.port=8080
Set your local MySQL credentials without committing real passwords to source control. For example, set DB_USERNAME and DB_PASSWORD in your terminal environment before starting the backend. Alternatively, change the local configuration for your machine, but do not commit credentials.

Windows PowerShell:
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "your_local_mysql_password"
Linux/macOS:
export DB_USERNAME=root
export DB_PASSWORD='your_local_mysql_password'
The backend is configured to run on port 8080. Hibernate is configured with ddl-auto=update; the supplied schema.sql remains the documented initial database schema.
3. Start the Spring Boot backend
Open a terminal in the backend/ directory.

Windows:
.\mvnw.cmd spring-boot:run
Linux/macOS:
./mvnw spring-boot:run
The API base URL is:
http://localhost:8080/api
4. Install and start the Angular frontend
Open another terminal in the frontend/ directory and run:
npm install
npm start
Angular's development server runs at:
http://localhost:4200
The backend CORS configuration permits the frontend origin http://localhost:4200 for the API routes.
5. Open the application
Visit http://localhost:4200 in your browser. The root frontend route redirects to the dashboard. The available application pages are Dashboard, Items, Warehouses, Stock Receipts, Stock Issues, and Stock Transfers.
REST API Reference
All endpoints are served from http://localhost:8080. Unless otherwise stated, request bodies for create and update operations are JSON. {id} represents the resource ID.
Items — /api/items
Method	Path	Purpose
GET	/api/items	Retrieve all items; optionally filter with ?search={text}.
GET	/api/items/{id}	Retrieve one item by ID.
POST	/api/items	Create an item.
PUT	/api/items/{id}	Update an existing item.
PATCH	/api/items/{id}/active	Change an item's active status using the active query parameter or request body.
DELETE	/api/items/{id}	Delete an item when it is not restricted by related records.
Warehouses — /api/warehouses
Method	Path	Purpose
GET	/api/warehouses	Retrieve all warehouses; optionally filter with ?search={text}.
GET	/api/warehouses/{id}	Retrieve one warehouse by ID.
POST	/api/warehouses	Create a warehouse.
PUT	/api/warehouses/{id}	Update an existing warehouse.
PATCH	/api/warehouses/{id}/active	Change a warehouse's active status using the active query parameter or request body.
DELETE	/api/warehouses/{id}	Delete a warehouse when it is not restricted by related records.
For the active-status PATCH endpoints, the controller accepts either ?active=true / ?active=false, or a JSON body such as {"active": true}.
Stock Receipts — /api/stock-receipts
Method	Path	Purpose
GET	/api/stock-receipts	Retrieve all stock receipt records.
GET	/api/stock-receipts/{id}	Retrieve one receipt by ID.
POST	/api/stock-receipts	Record a stock receipt.
PUT	/api/stock-receipts/{id}	Update an existing receipt.
DELETE	/api/stock-receipts/{id}	Delete a receipt, subject to stock validation.
Stock Issues — /api/stock-issues
Method	Path	Purpose
GET	/api/stock-issues	Retrieve all stock issue records.
GET	/api/stock-issues/{id}	Retrieve one issue by ID.
POST	/api/stock-issues	Record a stock issue.
PUT	/api/stock-issues/{id}	Update an existing issue.
DELETE	/api/stock-issues/{id}	Delete an issue, subject to stock validation.
Stock Transfers — /api/stock-transfers
Method	Path	Purpose
GET	/api/stock-transfers	Retrieve all stock transfer records.
GET	/api/stock-transfers/{id}	Retrieve one transfer by ID.
POST	/api/stock-transfers	Create a stock transfer.
PUT	/api/stock-transfers/{id}	Update an existing transfer.
DELETE	/api/stock-transfers/{id}	Delete a transfer.
Transfer status values defined by the backend are PENDING, COMPLETED, and CANCELLED. Only completed transfers affect warehouse stock balances.
Inventory — /api/inventory
Method	Path	Purpose
GET	/api/inventory/balances	Retrieve calculated item balances by warehouse. Supports optional warehouseId, itemId, and lowStockOnly query parameters.
GET	/api/inventory/summary	Retrieve the inventory summary used by the dashboard.
Example requests:
GET http://localhost:8080/api/inventory/balances
GET http://localhost:8080/api/inventory/balances?warehouseId=1
GET http://localhost:8080/api/inventory/balances?itemId=1
GET http://localhost:8080/api/inventory/balances?warehouseId=1&itemId=1&lowStockOnly=true
GET http://localhost:8080/api/inventory/summary
Inventory Calculation and Business Rules
The application calculates stock balances from movement records rather than maintaining a separate manually edited quantity for each item and warehouse.

Current stock balance:
Current Stock = Total Receipts
              - Total Issues
              - Completed Outgoing Transfers
              + Completed Incoming Transfers
Key rules implemented by the backend include:
- Receipt quantities, issue quantities, and transfer quantities must be greater than zero.
- A stock issue reduces the balance of the selected item in the selected warehouse.
- A completed transfer reduces stock in the source warehouse and increases stock in the destination warehouse. Pending and cancelled transfers do not change the calculated balance.
- A transfer must use different source and destination warehouses.
- The backend validates projected balances and rejects an operation that would make stock negative.
- Stock-changing create, update, and delete operations use transactional service methods. Updates account for the previous movement before applying the revised movement, and deletes validate the resulting balance.
- Inventory operations lock the relevant item and warehouse records while validating projected balances to help protect concurrent stock changes.
- Item and warehouse codes and movement reference numbers are unique in the database schema.
- Foreign-key relationships restrict deletion of items and warehouses that are referenced by stock movement records.
- The low-stock indicator compares the calculated balance with the item's configured reorder level.
Validation and business errors are handled by the backend's global exception handler and returned as API error responses. A business validation failure such as insufficient stock is reported as HTTP 400 Bad Request.
Postman API Testing
The current repository snapshot does not include postman/warehouse-api.postman_collection.json; the postman/ directory contains only .gitkeep. Therefore, there is no collection file in this ZIP to import.

When the collection JSON is added to the postman/ directory, import it into Postman as follows:
1. Open Postman.
2. Select Import.
3. Choose File and select postman/warehouse-api.postman_collection.json.
4. Import the collection.
5. Ensure the backend is running at http://localhost:8080 before sending requests.
Until the collection is added, the endpoints in the REST API Reference above can be created and tested manually in Postman using the http://localhost:8080 base URL.
Running Backend Tests
From the backend/ directory, run:

Windows:
.\mvnw.cmd test
Linux/macOS:
./mvnw test
Notes
- Start MySQL and the backend before using the frontend features that call the API.
- Ensure the database name and credentials match the backend configuration.
- Do not commit database passwords, API secrets, or other private credentials.
- The SQL sample-data file and Postman collection are placeholders/missing in the supplied project archive and need to be populated/added separately if those assets are required.
