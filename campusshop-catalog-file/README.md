# campusshop-catalog — Scenario A (local JSON file)

ILP **Coursework 3** reference implementation A. A Spring Boot (Java 21) catalog service that
persists items to a single local JSON file (`catalog.json`) with an in-memory index, and serves
filtered queries by streaming over that index. It exposes the **same REST contract** as
[Scenario B](../campusshop-catalog-cloud) (S3 + DynamoDB) — only the storage differs.

See the assignment: [the assignment spec](../cw3%20spec%20v2.md).

## Run

```bash
mvn test                       # unit tests, no Docker required
mvn spring-boot:run            # http://localhost:8080  (writes ./data/catalog.json)

# or as a container (persists to a ./data volume)
docker compose up --build
```

## API

| Method & Path | Behaviour |
|---|---|
| `POST /catalog/items` | Create an item (validate, store, generate `itemId`). `201` / `400` / `409` |
| `GET /catalog/items/{itemId}` | Get one item. `200` / `404` |
| `GET /catalog/items?category=&minPrice=&maxPrice=&inStock=` | Filtered list. `200` / `400` |
| `GET /catalog/items/{itemId}/raw` | Raw JSON (re-serialised from the stored record). `200` / `404` |
| `DELETE /catalog/items/{itemId}` | Delete an item. `204` / `404` |
| `GET /actuator/health` | Health. `200` |

```bash
curl -i -X POST http://localhost:8080/catalog/items -H "Content-Type: application/json" -d '{
  "sku":"BOOK-1","name":"Clean Code","category":"Books","price":32.50,"stockQuantity":120,
  "attributes":{"author":"Robert C. Martin"}}'

curl -i "http://localhost:8080/catalog/items?category=Books&minPrice=10&maxPrice=50&inStock=true"
```

## Configuration

| Property / env | Default | Meaning |
|---|---|---|
| `app.catalog.file` / `CATALOG_STORAGE_FILE` | `./data/catalog.json` | JSON catalog store path |
| `app.catalog.enforce-sku-uniqueness` / `ENFORCE_SKU_UNIQUENESS` | `true` | reject duplicate SKUs (`409`) |

## Design notes (for the CW3 comparison)

- The whole catalog is loaded into a `LinkedHashMap` on startup; filters are Java streams over it.
- Every write rewrites the file under a lock — note the partial-write / corruption window and the
  cost of holding the entire catalog in memory.
- `GET /{id}/raw` **re-serialises** the stored record (there is no separately preserved raw payload),
  so it includes the generated `itemId`/`createdAt` — contrast Scenario B's verbatim S3 object.
