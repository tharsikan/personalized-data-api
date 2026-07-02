# Personalized Data API

A high-performance Java API service that ingests shopper personalization data from an internal data pipeline and serves it to eCommerce servers in real time.

## Tech Stack

| Component | Technology |
|-----------|-----------|
| **Runtime** | Java 17, Spring Boot 3.3 |
| **Database** | PostgreSQL 16 |
| **Data Access** | Spring JDBC (`JdbcTemplate`) |
| **Migrations** | Flyway |
| **Connection Pool** | HikariCP |
| **Testing** | Testcontainers, JUnit 5, Mockito |
| **Containerization** | Docker, Docker Compose |

## Quick Start

```bash
# Start the service with PostgreSQL
cd src && docker-compose up --build
```

The API will be available at `http://localhost:8080`.

## API Reference

### Internal Interface (Data Team → Service)

**Replace a shopper's shelf**

```
POST /internal/v1/shelves
Content-Type: application/json

{
  "shopperId": "S-1000",
  "shelf": [
    { "productId": "MB-2093193398", "relevancyScore": 31.09 },
    { "productId": "BB-2144746855", "relevancyScore": 55.17 }
  ]
}
```

- Returns `202 Accepted`
- **Full replace** semantics: the payload becomes the shopper's entire shelf
- Send an empty `shelf` array to clear a shelf

**Upsert product metadata**

```
POST /internal/v1/products
Content-Type: application/json

{ "productId": "BB-2144746855", "category": "Babies", "brand": "Babyom" }
```

- Returns `202 Accepted`
- Category and brand are optional fields
- Automatically backfills any shelf entries referencing the same `productId`

### External Interface (eCommerce → Service)

**Get products by shopper**

```
GET /api/v1/shoppers/{shopperId}/products?category=Babies&brand=Babyom&limit=20
```

| Parameter | Type | Required | Default | Description |
|-----------|------|----------|---------|-------------|
| `shopperId` | String | Yes | — | Shopper identifier (path variable) |
| `category` | String | No | — | Filter by product category |
| `brand` | String | No | — | Filter by product brand |
| `limit` | Integer | No | `10` | Max results (`1`–`100`) |

Response:

```json
{
  "shopperId": "S-1000",
  "products": [
    {
      "productId": "BB-2144746855",
      "relevancyScore": 55.17,
      "category": "Babies",
      "brand": "Babyom"
    }
  ]
}
```

- Results are ordered by `relevancyScore` descending
- Unknown `shopperId` returns `200` with an empty `products` array, not a `404`

## Architecture & Design Decisions

### Denormalized Read Model

The `shopper_products` table stores `category` and `brand` copied from the `products` table at write time. This avoids a JOIN on every read — the external interface (eCommerce) is the only one with a hard real-time latency requirement.

### No Foreign Key Constraint

No FK from `shopper_products.product_id` to `products.product_id`. The data team's two feeds (shelf data, product metadata) are independent and may arrive out of order:

- **Shelf arrives first**: category/brand remain `NULL` in `shopper_products`
- **Metadata arrives late**: a backfill UPDATE propagates category/brand to all existing `shopper_products` rows referencing that `productId`

### Covering Index for Hot Read Path

```sql
CREATE INDEX idx_shopper_products_read
    ON shopper_products (shopper_id, category, brand, relevancy_score DESC)
    INCLUDE (product_id);
```

The external query (`WHERE shopper_id = ? [AND category = ?] [AND brand = ?] ORDER BY relevancy_score DESC LIMIT ?`) is satisfied via an index-only scan — all needed columns are either index keys or `INCLUDE`d.

### Transactional Shelf Replacement

Each `POST /internal/v1/shelves` uses a `DELETE` + `INSERT ... SELECT ... FROM unnest(...)` in a single `@Transactional` method:
- One round trip for each operation
- MVCC ensures readers never see a half-replaced shelf
- No need to diff old vs. new contents

### Why JDBC over JPA

The read query is a single hand-tuned `SELECT` against a purpose-built index. `JdbcTemplate` maps directly onto the SQL designed for the index, with no ORM overhead or query surprises.

## Running Locally (without Docker)

```bash
# Set environment variables (optional, defaults below)
set DB_URL=jdbc:postgresql://localhost:5432/personalized_data
set DB_USER=app
set DB_PASSWORD=app
set SERVER_PORT=8080

# Start the application
mvn spring-boot:run
```

## Running Tests

```bash
mvn test
```

- Integration tests use Testcontainers to spin up a real PostgreSQL container
- Unit tests use Mockito for service-layer testing
- Requires Docker to be running for integration tests

## Project Structure

```
src/
├── main/
│   ├── java/com/client/personalizeddata/
│   │   ├── controller/       # REST controllers (internal + external)
│   │   ├── dto/              # Request/response DTOs
│   │   ├── exception/        # Global error handling
│   │   ├── repository/       # JDBC data access
│   │   └── service/          # Business logic
│   └── resources/
│       ├── application.yml   # Application configuration
│       └── db/migration/     # Flyway migrations
├── test/
│   └── java/com/client/personalizeddata/
│       ├── integration/      # Container-graded integration tests
│       └── unit/             # Mockito unit tests
├── Dockerfile
└── docker-compose.yml