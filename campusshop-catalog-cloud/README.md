# campusshop-catalog — Scenario B (S3 + DynamoDB)

ILP **Coursework 3** reference implementation B. A Spring Boot (Java 21) catalog service that stores
the raw item JSON in **S3** (`catalog/{itemId}.json`) and queryable metadata in **DynamoDB**
(partition key `itemId`, `category-index` GSI), via **LocalStack**. It exposes the **same REST
contract** as [Scenario A](../campusshop-catalog-file) (local file) — only the storage differs.

See the assignment: [the assignment spec](../cw3%20spec%20v2.md).

## Run

```bash
mvn test                       # unit tests only (no AWS/LocalStack needed)

# full stack (app + LocalStack S3 + DynamoDB); the app creates the bucket + table on startup
docker compose up --build      # http://localhost:8080

# to run from the IDE instead, start LocalStack only and run CatalogApplication with
# AWS_ENDPOINT=http://localhost:4566
```

## API

Identical to Scenario A, plus the raw payload is returned **verbatim** from S3:

| Method & Path | Behaviour |
|---|---|
| `POST /catalog/items` | Validate, store raw JSON in S3, write metadata to DynamoDB. `201` / `400` / `409` |
| `GET /catalog/items/{itemId}` | Get one item (from DynamoDB). `200` / `404` |
| `GET /catalog/items?category=&minPrice=&maxPrice=&inStock=` | Filter (category → GSI query; else scan). `200` / `400` |
| `GET /catalog/items/{itemId}/raw` | Original JSON, **verbatim** from the S3 object. `200` / `404` |
| `DELETE /catalog/items/{itemId}` | Delete metadata + raw object. `204` / `404` |
| `GET /actuator/health` | Health. `200` |

## Configuration (environment)

| Env | Default | Meaning |
|---|---|---|
| `AWS_ENDPOINT` | `http://localhost:4566` | LocalStack endpoint |
| `AWS_REGION` | `eu-central-1` | region |
| `CATALOG_RAW_BUCKET` | `campusshop-catalog-raw` | S3 bucket for raw JSON |
| `CATALOG_TABLE` | `catalog-items` | DynamoDB metadata table |
| `ENFORCE_SKU_UNIQUENESS` | `true` | reject duplicate SKUs (`409`) |

## Design notes (for the CW3 comparison)

- Two stores kept consistent: the DynamoDB item carries `rawObjectKey` pointing at the S3 object.
  Note the partial-failure window (S3 write succeeds, DynamoDB write fails → orphaned object).
- Category filters use a **query** on the `category-index` GSI; with no category it falls back to a
  **scan**. `existsBySku` is a scan (no SKU GSI) — a deliberate trade-off to evaluate.
- The DynamoDB projection omits free-form `attributes`; those live only in the S3 raw payload, so
  the queryable view and the raw payload differ.
