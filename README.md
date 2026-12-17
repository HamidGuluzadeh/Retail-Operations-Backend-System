<div align="center">

# 🛒 Retail Operations Backend System

### Modular Monolith Backend for Multi-Store Retail & POS Operations

</div>

---

## 📖 Overview

**Retail Operations Backend System** is a backend application built for multi-store retail chains (express stores, supermarkets, hypermarkets). It covers the full in-store operational cycle: product catalog and store assortment, staff and role management, supplier purchasing, goods receiving, batch-level inventory with expiry tracking, inter-store stock transfers, and a complete **Point of Sale (POS)** module with cashier shifts, sales, returns and cash control.

The system is built as a **Modular Monolith** — a single Spring Boot application split into clearly separated domain modules (`auth`, `staff`, `catalog`, `inventory`, `supply`, `pos`), each with its own controllers, services, repositories, entities, DTOs and MapStruct mappers. Every stock change is recorded as an auditable **stock movement**, inventory is consumed using a **FEFO (First Expired, First Out)** strategy, and sales documents (receipts, return slips, Z-reports) are generated as **PDF** files with embedded QR codes.

---

## ✨ Features

### 🔐 Security & Access Control
- Stateless authentication with **Spring Security + JWT** (Access and Refresh tokens).
- Access token lifetime: **10 minutes**; refresh token lifetime: **7 days**.
- Refresh tokens are stored as **SHA-256 hashes** and revoked on logout, password change and password reset.
- Role-based access control with `@PreAuthorize` across four roles: `HQ_ADMIN`, `STORE_MANAGER`, `STORE_STAFF`, `CASHIER`.
- Store-scoped business rules (e.g. a manager cannot approve another store's shift or return, a cashier can only operate their own shift).
- Optimistic locking (`@Version`) on key entities with centralized conflict handling.

### 🏷️ Catalog & Assortment
- Hierarchical **categories** with subcategories and status lifecycle (`ACTIVE`, `INACTIVE`, `ARCHIVED`).
- **Products** with SKU, VAT rate, unit of measure (`PIECE`, `KILOGRAM`, `LITER`, `PACK`, …) and storage conditions (`AMBIENT`, `CHILLED`, `FROZEN`, `HUMIDITY_CONTROLLED`).
- Multiple **barcodes** per product (`EAN_13`, `EAN_8`, `UPC_A`, `WEIGHT_PLU`, `INTERNAL`) with a primary barcode.
- Per-store **assortment** (`StoreProduct`) with store-specific prices and base price synchronization.

### 🏢 Inventory & Logistics (FEFO)
- **FEFO allocation engine** — outbound stock is consumed from batches ordered by expiry date (`ORDER BY expiryDate ASC NULLS LAST, createdAt ASC`).
- Batch-level tracking with statuses `ACTIVE`, `EXPIRING_SOON`, `EXPIRED`, `DEPLETED`, `QUARANTINED`.
- **Automated batch expiry scheduler** (daily cron, configurable "expiring soon" threshold — default 7 days).
- Mandatory expiry dates for chilled and frozen products; expired batches cannot be sold or transferred.
- **Weighted Average Cost (WAC)** recalculation on every inbound movement.
- Stock reservation, min/max stock thresholds, manual adjustments and stocktake corrections.
- Full audit trail through `StockMovement` records (`SUPPLY_RECEIPT`, `POS_SALE`, `POS_RETURN`, `TRANSFER_IN/OUT`, `ADJUSTMENT_IN/OUT`, `DAMAGE_WRITE_OFF`, `EXPIRY_WRITE_OFF`, `STOCKTAKE_CORRECTION`).
- Automatic `OUT_OF_STOCK` / `ACTIVE` switching of store products based on available stock.

### 🚚 Inter-Store Stock Transfers
- Transfer workflow: `DRAFT` → `APPROVED` → `IN_TRANSIT` → `RECEIVED` (or `CANCELLED`).
- Ship and receive steps generate paired `TRANSFER_OUT` / `TRANSFER_IN` movements that preserve batch information.

### 📦 Supply & Purchasing
- **Supplier** management with status control (`ACTIVE`, `INACTIVE`, `BLOCKED`).
- **Purchase orders**: `DRAFT` → `APPROVED` → `ORDERED` → `PARTIALLY_RECEIVED` / `RECEIVED` (or `CANCELLED`).
- **Goods receipts** linked to purchase order lines; completing a receipt posts stock into inventory batches and updates order progress.

### 💳 Point of Sale (POS)
- **Cash registers** per store (`ACTIVE`, `MAINTENANCE`, `INACTIVE`).
- **Cashier shifts** with opening float, expected vs. counted cash and automatic variance calculation; variances above **1.00** move the shift to `DISCREPANCY_REVIEW` for manager approval.
- **Sales** by store product ID or barcode, with line and receipt-level discounts, VAT-inclusive tax calculation and split payments (`CASH`, `CARD`, `QR_PAY`, `GIFT_CARD`) including change calculation.
- **Voiding** of completed sales within an open shift.
- **Sale returns** with reasons (`CUSTOMER_CHANGED_MIND`, `DEFECTIVE_OR_DAMAGED`, `EXPIRED_PRODUCT`, …) and dispositions (`RESTOCKABLE` → back into the original batch, `DAMAGED_WRITE_OFF` → written off); refunds only via payment methods used on the original receipt.
- **Cash movements**: `FLOAT_IN`, `SAFE_DROP`, `PAY_OUT`.

### 🧾 PDF Documents
- Sale receipts, return slips and shift **Z-reports** rendered with **Thymeleaf + OpenHTMLtoPDF**.
- Two paper formats: `THERMAL_80MM` (receipt printer roll, auto height) and `A4`.
- Embedded **QR codes** (ZXing) and Unicode-safe DejaVu fonts; configurable company name, time zone and receipt footer.

### 🛠️ Infrastructure & Deployment
- Single PostgreSQL database with **26 Liquibase changesets** applied automatically on startup.
- **Swagger / OpenAPI** documentation via springdoc.
- **Docker Compose** for PostgreSQL and a `Dockerfile` for packaging the application.

---

## 🏗️ Architecture

```text
Retail-Operations-Backend-System/
├── src/main/java/com/retail/ops/
│   ├── auth/                 # Login, JWT, Refresh Tokens, Users
│   ├── staff/                # Stores, Employees, Roles
│   ├── catalog/              # Categories, Products, Barcodes, Store Assortment
│   ├── inventory/            # FEFO Logic, Batches, Stock Movements, Transfers, Expiry Scheduler
│   ├── supply/               # Suppliers, Purchase Orders, Goods Receipts
│   ├── pos/                  # Cash Registers, Shifts, Sales, Returns, Cash Movements, PDF Docs
│   └── common/               # Security, JWT config, Swagger, Exceptions, PDF rendering
├── src/main/resources/
│   ├── db/changelog/         # Liquibase migrations (v1_0, 26 changesets)
│   ├── templates/pdf/        # Thymeleaf templates (receipt, return slip, shift report)
│   ├── fonts/                # DejaVu fonts for PDF rendering
│   └── application.yaml      # Application configuration
├── docker-compose.yaml       # Infrastructure (PostgreSQL)
├── Dockerfile                # Application container image
├── build.gradle              # Gradle build configuration
└── README.md                 # Project documentation
```

Each module follows the same layered structure:

```text
<module>/
├── controller/   # REST endpoints
├── service/      # Service interfaces + implement/ (business logic)
├── repository/   # Spring Data JPA repositories
├── entity/       # JPA entities
├── dto/          # request / response records
├── mapper/       # MapStruct mappers
└── model/        # Enums (statuses, types)
```

---

## 🗄️ Data Model

| Module | Key Entities |
|---|---|
| `auth` | `User`, `RefreshToken` |
| `staff` | `Store`, `Employee` |
| `catalog` | `Category`, `Product`, `ProductBarcode`, `StoreProduct` |
| `inventory` | `StoreInventory`, `InventoryBatch`, `StockMovement`, `StockTransfer`, `StockTransferItem` |
| `supply` | `Supplier`, `PurchaseOrder`, `PurchaseOrderItem`, `GoodsReceipt`, `GoodsReceiptItem` |
| `pos` | `CashRegister`, `CashierShift`, `CashMovement`, `SaleTransaction`, `SaleItem`, `SalePayment`, `SaleReturn`, `SaleReturnItem` |

> **Supply Flow:** `PURCHASE_ORDER (DRAFT)` → `APPROVED` → `ORDERED` → `GOODS_RECEIPT (COMPLETED)` → `SUPPLY_RECEIPT` movement → `InventoryBatch` created / updated → `PARTIALLY_RECEIVED` / `RECEIVED`

> **POS Sale Flow:** `SHIFT OPEN` → `SALE CREATED` → FEFO batch deduction (`POS_SALE`) → payments applied to shift → `COMPLETED` → `PARTIALLY_RETURNED` / `FULLY_RETURNED` / `VOIDED`

> **Shift Flow:** `OPEN` → close with counted cash → `CLOSED` (variance ≤ 1.00) / `DISCREPANCY_REVIEW` → manager approval → `CLOSED`

---

## 🚀 Tech Stack

| Layer | Technology |
|---|---|
| **Language** | Java 25 (Gradle toolchain) |
| **Framework** | Spring Boot 4.x (Web MVC, Data JPA, Validation) |
| **Security** | Spring Security + JWT (jjwt 0.12) |
| **Database** | PostgreSQL 17 |
| **Migrations** | Liquibase |
| **Mapping** | MapStruct, Lombok |
| **API Docs** | springdoc-openapi (Swagger UI) |
| **PDF & QR** | Thymeleaf, OpenHTMLtoPDF, ZXing |
| **Scheduling** | Spring `@Scheduled` |
| **Build Tool** | Gradle |
| **Testing** | JUnit 5, Mockito |
| **Containerization**| Docker + Docker Compose |

---

## ⚙️ Getting Started

### Prerequisites

Make sure you have the following installed:

- [Java 25+](https://adoptium.net/)
- [Docker & Docker Compose](https://www.docker.com/get-started)

### Installation

1. Clone the repository:
   ```bash
   git clone https://github.com/HamidGuluzadeh/Retail-Operations-Backend-System.git
   cd Retail-Operations-Backend-System
   ```
2. Create a `.env` file (or export the variables) listed in the [Environment Variables](#-environment-variables) section.
3. Start the infrastructure (PostgreSQL):
   ```bash
   docker-compose up -d
   ```
4. Run the application:
   ```bash
   ./gradlew bootRun
   ```
5. Open Swagger UI:
   ```text
   http://localhost:${SERVER_PORT}/retail-service/swagger-ui.html
   ```

> All endpoints are served under the context path **`/retail-service`**.

---

## 📡 API Endpoints

### Auth & Users (`auth`)

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/v1/auth/login` | Login and receive JWT tokens |
| `POST` | `/api/v1/auth/refresh` | Refresh access token |
| `POST` | `/api/v1/auth/logout` | Revoke all active refresh tokens |
| `GET` | `/api/v1/users/me` | Get current user |
| `GET` | `/api/v1/users/{userId}` | Get user details |
| `GET` | `/api/v1/users/store/{storeId}` | List users of a store |
| `GET` | `/api/v1/users/store/code/{storeCode}` | List users by store code |
| `POST` | `/api/v1/users` | Create a user account for an employee |
| `PATCH` | `/api/v1/users/{userId}/username` | Change username |
| `PATCH` | `/api/v1/users/me/password` | Change own password |
| `PATCH` | `/api/v1/users/{userId}/password` | Reset a user's password |

### Stores & Employees (`staff`)

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/v1/stores` | List all stores |
| `GET` | `/api/v1/stores/{storeId}` | Get store details |
| `GET` | `/api/v1/stores/code/{code}` | Get store by code |
| `POST` | `/api/v1/stores` | Create a new store |
| `PUT` | `/api/v1/stores/{storeId}` | Update a store |
| `PATCH` | `/api/v1/stores/{storeId}` | Change store status |
| `GET` | `/api/v1/employees/store/{storeId}` | List employees of a store |
| `GET` | `/api/v1/employees/{employeeId}` | Get employee details |
| `POST` | `/api/v1/employees` | Create an employee |
| `PUT` | `/api/v1/employees/{employeeId}` | Update an employee |
| `PATCH` | `/api/v1/employees/{employeeId}/transfer` | Transfer employee to another store |
| `PATCH` | `/api/v1/employees/{employeeId}/role` | Change employee role |
| `PATCH` | `/api/v1/employees/{employeeId}/status` | Change employee status |

### Catalog (`catalog`)

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/v1/categories` | List categories |
| `GET` | `/api/v1/categories/{categoryId}` | Get category details |
| `GET` | `/api/v1/categories/code/{code}` | Get category by code |
| `GET` | `/api/v1/categories/{parentId}/subcategories` | List subcategories |
| `POST` | `/api/v1/categories` | Create a category |
| `PUT` | `/api/v1/categories/{categoryId}` | Update a category |
| `PATCH` | `/api/v1/categories/{categoryId}/status` | Change category status |
| `GET` | `/api/v1/products` | List products |
| `GET` | `/api/v1/products/{productId}` | Get product details |
| `GET` | `/api/v1/products/sku/{sku}` | Get product by SKU |
| `GET` | `/api/v1/products/barcode/{barcode}` | Get product by barcode |
| `POST` | `/api/v1/products` | Create a product |
| `PUT` | `/api/v1/products/{productId}` | Update a product |
| `PATCH` | `/api/v1/products/{productId}/price` | Update base price |
| `PATCH` | `/api/v1/products/{productId}/status` | Change product status |
| `POST` | `/api/v1/products/{productId}/barcodes` | Add a barcode |
| `PATCH` | `/api/v1/products/{productId}/barcodes/{barcodeId}/primary` | Set primary barcode |
| `DELETE` | `/api/v1/products/{productId}/barcodes/{barcodeId}` | Remove a barcode |
| `GET` | `/api/v1/store-products/store/{storeId}` | List store assortment |
| `GET` | `/api/v1/store-products/{storeProductId}` | Get store product |
| `GET` | `/api/v1/store-products/store/{storeId}/product/{productId}` | Get store product by product |
| `GET` | `/api/v1/store-products/store/{storeId}/product/barcode/{barcode}` | Get store product by barcode |
| `POST` | `/api/v1/store-products` | Assign a product to a store |
| `PATCH` | `/api/v1/store-products/{storeProductId}/price` | Update store price |
| `PATCH` | `/api/v1/store-products/{storeProductId}/status` | Change store product status |
| `POST` | `/api/v1/store-products/product/{productId}/sync-base-price` | Sync base price to all stores |

### Inventory (`inventory`)

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/v1/store-inventories/store/{storeId}` | List stock balances of a store |
| `GET` | `/api/v1/store-inventories/{storeInventoryId}` | Get stock balance |
| `GET` | `/api/v1/store-inventories/store/{storeId}/product/{productId}` | Get stock balance by product |
| `PATCH` | `/api/v1/store-inventories/{storeInventoryId}/thresholds` | Update min/max thresholds |
| `POST` | `/api/v1/store-inventories/adjustments` | Manual adjustment / write-off / stocktake |
| `GET` | `/api/v1/inventory-batches/store/{storeId}` | List batches of a store |
| `GET` | `/api/v1/inventory-batches/{batchId}` | Get batch details |
| `PATCH` | `/api/v1/inventory-batches/{batchId}/status` | Change batch status (e.g. quarantine) |
| `POST` | `/api/v1/inventory-batches/refresh-expiry` | Manually run expiry status refresh |
| `GET` | `/api/v1/stock-movements/store/{storeId}` | List stock movements (filterable) |
| `GET` | `/api/v1/stock-movements/reference/{referenceType}/{referenceId}` | Movements of a source document |

### Stock Transfers (`inventory`)

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/v1/stock-transfers` | List transfers |
| `GET` | `/api/v1/stock-transfers/{transferId}` | Get transfer details |
| `GET` | `/api/v1/stock-transfers/number/{transferNumber}` | Get transfer by number |
| `POST` | `/api/v1/stock-transfers` | Create a transfer |
| `PUT` | `/api/v1/stock-transfers/{transferId}` | Update a transfer |
| `POST` | `/api/v1/stock-transfers/{transferId}/items` | Add a transfer item |
| `DELETE` | `/api/v1/stock-transfers/{transferId}/items/{itemId}` | Remove a transfer item |
| `POST` | `/api/v1/stock-transfers/{transferId}/approve` | Approve a transfer |
| `POST` | `/api/v1/stock-transfers/{transferId}/ship` | Ship (stock out of source store) |
| `POST` | `/api/v1/stock-transfers/{transferId}/receive` | Receive (stock into target store) |
| `POST` | `/api/v1/stock-transfers/{transferId}/cancel` | Cancel a transfer |

### Supply & Purchasing (`supply`)

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/v1/suppliers` | List suppliers |
| `GET` | `/api/v1/suppliers/{supplierId}` | Get supplier details |
| `GET` | `/api/v1/suppliers/code/{code}` | Get supplier by code |
| `POST` | `/api/v1/suppliers` | Create a supplier |
| `PUT` | `/api/v1/suppliers/{supplierId}` | Update a supplier |
| `PATCH` | `/api/v1/suppliers/{supplierId}/status` | Change supplier status |
| `GET` | `/api/v1/purchase-orders` | List purchase orders |
| `GET` | `/api/v1/purchase-orders/{orderId}` | Get purchase order |
| `GET` | `/api/v1/purchase-orders/number/{orderNumber}` | Get purchase order by number |
| `POST` | `/api/v1/purchase-orders` | Create a purchase order |
| `PUT` | `/api/v1/purchase-orders/{orderId}` | Update a purchase order |
| `POST` | `/api/v1/purchase-orders/{orderId}/items` | Add an order item |
| `PUT` | `/api/v1/purchase-orders/{orderId}/items/{itemId}` | Update an order item |
| `DELETE` | `/api/v1/purchase-orders/{orderId}/items/{itemId}` | Remove an order item |
| `PATCH` | `/api/v1/purchase-orders/{orderId}/approve` | Approve a purchase order |
| `PATCH` | `/api/v1/purchase-orders/{orderId}/order` | Mark as ordered (sent to supplier) |
| `PATCH` | `/api/v1/purchase-orders/{orderId}/cancel` | Cancel a purchase order |
| `GET` | `/api/v1/goods-receipts` | List goods receipts |
| `GET` | `/api/v1/goods-receipts/{receiptId}` | Get goods receipt |
| `GET` | `/api/v1/goods-receipts/number/{receiptNumber}` | Get goods receipt by number |
| `GET` | `/api/v1/goods-receipts/purchase-order/{orderId}` | Receipts of a purchase order |
| `POST` | `/api/v1/goods-receipts` | Create a goods receipt |
| `PUT` | `/api/v1/goods-receipts/{receiptId}` | Update a goods receipt |
| `POST` | `/api/v1/goods-receipts/{receiptId}/items` | Add a receipt item |
| `PUT` | `/api/v1/goods-receipts/{receiptId}/items/{itemId}` | Update a receipt item |
| `DELETE` | `/api/v1/goods-receipts/{receiptId}/items/{itemId}` | Remove a receipt item |
| `PATCH` | `/api/v1/goods-receipts/{receiptId}/complete` | Complete and post stock to inventory |
| `PATCH` | `/api/v1/goods-receipts/{receiptId}/cancel` | Cancel a goods receipt |

### Point of Sale (`pos`)

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/v1/cash-registers/store/{storeId}` | List registers of a store |
| `GET` | `/api/v1/cash-registers/store/{storeId}/active` | List active registers |
| `GET` | `/api/v1/cash-registers/store/{storeId}/code/{registerCode}` | Get register by code |
| `GET` | `/api/v1/cash-registers/{registerId}` | Get register details |
| `POST` | `/api/v1/cash-registers` | Create a cash register |
| `PUT` | `/api/v1/cash-registers/{registerId}` | Update a cash register |
| `PATCH` | `/api/v1/cash-registers/{registerId}/status` | Change register status |
| `GET` | `/api/v1/cashier-shifts/store/{storeId}` | List shifts of a store |
| `GET` | `/api/v1/cashier-shifts/register/{registerId}/open` | Open shift of a register |
| `GET` | `/api/v1/cashier-shifts/cashier/{cashierId}/open` | Open shift of a cashier |
| `GET` | `/api/v1/cashier-shifts/{shiftId}` | Get shift details |
| `GET` | `/api/v1/cashier-shifts/{shiftId}/z-report` | Shift Z-report (PDF) |
| `POST` | `/api/v1/cashier-shifts/open` | Open a shift |
| `PATCH` | `/api/v1/cashier-shifts/{shiftId}/close` | Close a shift with counted cash |
| `PATCH` | `/api/v1/cashier-shifts/{shiftId}/approve-discrepancy` | Approve a cash discrepancy |
| `GET` | `/api/v1/cash-movements/shift/{shiftId}` | List cash movements of a shift |
| `POST` | `/api/v1/cash-movements` | Register float-in / safe drop / pay-out |
| `GET` | `/api/v1/sales/store/{storeId}` | List sales of a store |
| `GET` | `/api/v1/sales/shift/{shiftId}` | List sales of a shift |
| `GET` | `/api/v1/sales/receipt/{receiptNumber}` | Get sale by receipt number |
| `GET` | `/api/v1/sales/{transactionId}` | Get sale details |
| `GET` | `/api/v1/sales/{transactionId}/pdf` | Sale receipt (PDF) |
| `POST` | `/api/v1/sales` | Create a sale (FEFO stock deduction) |
| `PATCH` | `/api/v1/sales/{transactionId}/void` | Void a sale |
| `GET` | `/api/v1/sale-returns/store/{storeId}` | List returns of a store |
| `GET` | `/api/v1/sale-returns/shift/{shiftId}` | List returns of a shift |
| `GET` | `/api/v1/sale-returns/transaction/{transactionId}` | Returns of a sale |
| `GET` | `/api/v1/sale-returns/number/{returnNumber}` | Get return by number |
| `GET` | `/api/v1/sale-returns/{returnId}` | Get return details |
| `GET` | `/api/v1/sale-returns/{returnId}/pdf` | Return slip (PDF) |
| `POST` | `/api/v1/sale-returns` | Process a sale return |

> PDF endpoints accept `format` (`THERMAL_80MM` / `A4`) and `download` (`true` / `false`) query parameters.

---

## 🔑 Authentication Flow

```text
Client                         Retail Service                    PostgreSQL
  │                               │                                  │
  ├──── POST /auth/login ────────▶│                                  │
  │                               │──── Validate credentials ───────▶│
  │                               │──── Store refresh token hash ───▶│
  │◀─── { accessToken,           │                                  │
  │        refreshToken } ────────│                                  │
  │                               │                                  │
  ├──── API Request + Bearer ────▶│  JwtAuthFilter validates token   │
  │                               │  @PreAuthorize checks role       │
  │◀──────── Response ────────────│                                  │
  │                               │                                  │
  ├──── POST /auth/refresh ──────▶│──── Verify hash, not revoked ───▶│
  │◀─── New accessToken ──────────│                                  │
```

---

## 👥 Roles & Permissions

| Role | Scope |
|---|---|
| `HQ_ADMIN` | Full access: stores, catalog, suppliers, purchase order approval, all stores' data |
| `STORE_MANAGER` | Own store: employees, assortment prices, inventory, purchasing, shift discrepancies, returns, voids |
| `STORE_STAFF` | Stock transfer operations (create, ship, receive) |
| `CASHIER` | Own shift: open/close shift, sales, cash movements |

---

## 🐳 Docker Configuration

The `docker-compose.yaml` provides the local infrastructure required by the application:

```yaml
services:
  postgres:  # PostgreSQL 17 database (persistent volume: pgdata)
```

Build and package the application image:

```bash
./gradlew bootJar
docker build -t retail-operations .
```

---

## 📁 Environment Variables

The following variables are referenced in `application.yaml` and `docker-compose.yaml`:

| Variable | Description |
|---|---|
| `DB_URL` | JDBC connection URL (e.g., `jdbc:postgresql://localhost:5432/retail_db`) |
| `DB_NAME` | Database name (also used as the container name) |
| `DB_USER` | Database username |
| `DB_PASSWORD` | Database password |
| `DB_PORT` | Host port mapped to PostgreSQL |
| `SERVER_PORT` | Application HTTP port |
| `JWT_SECRET` | Secret key for token signing (at least 32 characters) |
| `DOCUMENT_COMPANY_NAME` | Company name printed on receipts and reports |

Additional settings in `application.yaml`:

| Property | Default | Description |
|---|---|---|
| `jwt.accessToken.expiration-minutes` | `10` | Access token lifetime |
| `jwt.refreshToken.expiration-days` | `7` | Refresh token lifetime |
| `app.documents.time-zone` | `Asia/Baku` | Time zone used in documents |
| `app.inventory.scheduler.expiry.cron` | `0 5 0 * * *` | Batch expiry check schedule (daily 00:05) |
| `app.inventory.scheduler.expiry.threshold-days` | `7` | Days before expiry to mark `EXPIRING_SOON` |

---

## 🗃️ Database

- **Engine:** PostgreSQL 17
- **Architecture:** Single shared database for all modules (modular monolith).
- **Schema Management:** Automated via Liquibase on startup (`db/changelog/v1_0`, 26 changesets: stores, employees, users, refresh tokens, categories, products, barcodes, store products, inventories, batches, stock movements, transfers, suppliers, purchase orders, goods receipts, cash registers, shifts, cash movements, sales, payments, returns).
- **Hibernate:** `ddl-auto: none` — the schema is fully controlled by migrations.

---

## 👨‍💻 Author

<div align="center">

**Hamid Guluzadeh**

[![GitHub](https://img.shields.io/badge/GitHub-hamidguluzadeh-181717?style=for-the-badge&logo=github&logoColor=white)](https://github.com/hamidguluzadeh)

</div>
