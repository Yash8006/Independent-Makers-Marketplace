# Independent Makers Marketplace

Lab 02 covers seller profiles and their product listings. A seller can own several products. Each product belongs to one existing seller.

## Run locally

Use Java 17 and PostgreSQL. Create a database with a local role that can create tables. For example, if your PostgreSQL role matches your system username, run

```sh
createdb makers
export DB_USER="$(whoami)"
./mvnw package
java -jar target/independent-makers-marketplace-0.0.1-SNAPSHOT.jar
```

Set `DB_PASSWORD` in your environment if the role needs a password. Set `DB_URL` to override `jdbc:postgresql://localhost:5432/makers`. Hibernate creates or updates the tables at startup. On Windows use `mvnw.cmd` for the build.

## Try the API

Start with an empty database. Use the returned profile ID in place of 1 in the listing request and owner lookup.

```sh
api=http://localhost:8080/api
curl -i "$api/profiles" -H 'Content-Type: application/json' \
  -d '{"shopName":"Clay Studio","email":"clay@example.test","description":"Makes ceramic kitchenware","tags":["ceramics"]}'

curl -i "$api/listings" -H 'Content-Type: application/json' \
  -d '{"name":"Glazed tea mug","description":"Handmade blue stoneware mug","tags":["drinkware"],"ownerId":1}'

curl "$api/profiles/search?tag=Ceramics"
curl "$api/listings/search?tag=DRINKWARE"
curl "$api/listings/by-owner/1"
```

## Request and response fields

- A profile has `shopName`, `email`, `description` and `tags`. Contact emails are stored in lowercase and must be unique.
- A listing has `name`, `description`, `tags` and `ownerId`. The owner ID keeps responses small and lets a seller's details change independently of the product.
- Each resource has separate create, replace, patch and response DTOs. Responses add the generated `id`. Send only editable fields in requests.
- POST and PUT require every editable field. Text must be nonblank. Tags are an array of nonblank strings. An empty array clears the tags.
- PATCH treats an explicit null like an omitted field. Both keep the old value. A supplied tag array replaces the entire set.

## Request checklist

Use the IDs from the example above. All paths below start with `/api`. Send JSON for writes.

| Method | Profile example | Listing example | Expected result |
| --- | --- | --- | --- |
| POST | /profiles | /listings | 201 with generated ID |
| GET | /profiles | /listings | 200 with an array |
| GET | /profiles/1 | /listings/1 | 200 with the saved fields and ID |
| GET | /profiles/search?tag=CERAMICS | /listings/search?tag=Drinkware | 200 with each matching record once |
| GET | | /listings/by-owner/1 | 200 with this seller's products |
| PATCH | /profiles/1 | /listings/1 | 200 with only the supplied fields changed |
| PUT | /profiles/1 | /listings/1 | 200 with the same ID and all editable fields replaced |

For each resource, send `{"description":"Updated description"}` with PATCH. Compare the response with the previous GET. Only the description should change. Repeat with `{"description":null}` and check that the updated text remains. For PUT, edit the original POST body and change the tags. Search for the old and new tags to confirm the replacement.

- Search for a partial tag such as `ceram` or an absent tag. Expect 200 and `[]`. A seller with no listings also returns `[]` for the owner lookup.
- Try a blank name, an incomplete PUT or a fractional owner ID. Expect 400.
- Request an unknown ID, use a missing owner in a listing, or look up that owner's listings. Expect 404.
- Create another seller with `CLAY@example.test` while Clay Studio exists. Expect 409.
- Restart the application against the same database and repeat both GET-by-ID requests and the owner lookup.

## Verification

Built with Java 17 and the Maven wrapper. Against PostgreSQL 17, 48 HTTP requests passed across all 13 endpoints, including the error and update cases above. After restarting the packaged application, three more requests confirmed the saved profile, listing and owner relationship.
# Independent-Makers-Marketplace
