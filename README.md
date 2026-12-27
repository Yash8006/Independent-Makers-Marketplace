# Independent Makers Marketplace — Lab 03

The API stores seller profiles and their product listings in PostgreSQL. Lab 03 adds input validation, paged collection responses and a common error format to the 13 Lab 02 routes.

## Setup

Use JDK 17 and PostgreSQL. The Maven wrapper downloads Maven. These commands assume your PostgreSQL role matches your system username and can create databases and tables.

```sh
export DB_USER="$(whoami)"
createdb makers
createdb makers_test
./mvnw verify
java -jar target/independent-makers-marketplace-0.0.1-SNAPSHOT.jar
```

Skip the first database creation if you already have the Lab 02 database. Keep the test database separate and empty. The tests roll back their changes. On Windows use `mvnw.cmd`. If the wrapper lacks execute permission on macOS or Linux, run `chmod +x mvnw`.

| Setting | Default |
| --- | --- |
| DB_USER | Required PostgreSQL username |
| DB_PASSWORD | Empty. Supply it through the environment if needed. |
| DB_URL | jdbc:postgresql://localhost:5432/makers |
| TEST_DB_URL | jdbc:postgresql://localhost:5432/makers_test |

Hibernate updates the tables at startup. To run the API alone, use `./mvnw spring-boot:run`.

## Requests

Send JSON with `Content-Type: application/json`. Start with the examples below and substitute the returned IDs in later requests.

```sh
api=http://localhost:8080/api
curl -i "$api/profiles" -H 'Content-Type: application/json' \
  -d '{"shopName":"Clay Studio","email":"clay@example.test","description":"Makes ceramic kitchenware","tags":["ceramics"]}'

curl -i "$api/listings" -H 'Content-Type: application/json' \
  -d '{"name":"Glazed tea mug","description":"Handmade blue stoneware mug","tags":["drinkware"],"ownerId":1}'

curl "$api/profiles/search?tag=CeRaMiCs&page=0&size=5"
curl "$api/listings/search?tag=drinkware"
curl "$api/listings/by-owner/1"
curl -i -X PATCH "$api/listings/1" -H 'Content-Type: application/json' -d '{"tags":[]}'
```

| Method | Profiles | Listings | Success |
| --- | --- | --- | --- |
| POST | /api/profiles | /api/listings | 201 with generated ID |
| GET | /api/profiles | /api/listings | 200 with a page |
| GET | /api/profiles/{id} | /api/listings/{id} | 200 with one record |
| PUT | /api/profiles/{id} | /api/listings/{id} | 200 with the replacement and original ID |
| PATCH | /api/profiles/{id} | /api/listings/{id} | 200 with the updated record |
| GET | /api/profiles/search?tag=ceramics | /api/listings/search?tag=drinkware | 200 with a page of exact, case-insensitive matches |
| GET | | /api/listings/by-owner/{ownerId} | 200 with the seller's listings |

POST and PUT require all fields shown in their respective examples. PATCH accepts any subset. Omitted values stay unchanged, `{}` is a no-op, `null` returns 400 and `[]` clears tags. A supplied tag array replaces the previous tags.

- Names must have 2–100 characters and descriptions 5–1000 after trimming.
- Email must be valid, at most 254 characters and unique regardless of case.
- Supply 0–10 tags. Each tag and the search term must have 1–40 characters after trimming.
- IDs must be positive integers. Each product references an existing profile through `ownerId`.

## Pagination and errors

All five collection routes accept zero-based `page` (default 0) and `size` (default 10, range 1–100). Results are sorted by ascending ID. A page beyond the last one has empty content and retains the matching totals. A search with no matches returns

```json
{"content":[],"page":0,"size":10,"totalElements":0,"totalPages":0,"first":true,"last":true}
```

For example, `GET /api/listings?size=0` returns HTTP 400 with a field message like

```json
{"status":400,"message":"Invalid request parameters","path":"/api/listings","errors":{"size":"must be greater than or equal to 1"}}
```

Missing profiles, owners and listings return 404. A duplicate contact email returns 409. Non-field errors use an empty `errors` object. The server logs unexpected failures and returns 500 with the message `Internal server error`.

## Verification

Run `./mvnw test` for the executable request checks. All six tests passed with Java 17 and PostgreSQL 17.

- Create sellers and products, then check all five paged queries, distinct tag counts, ordering, empty pages and out-of-range requests.
- Check PUT, PATCH, omitted fields, explicit nulls, tag clearing and unchanged data after failed writes.
- Check unknown records, owner references and email conflicts.
- Send malformed JSON, invalid IDs, parameters and request types. Verify 400, 405 and 415 responses.
- Check trimmed length limits and large page indices.
- Simulate a failure in a test-only controller and verify the exact 500 response. The stack trace logged by this test is expected.
