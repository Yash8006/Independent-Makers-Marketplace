package edu.sst.independentmakersmarketplace;

import edu.sst.independentmakersmarketplace.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=${TEST_DB_URL:jdbc:postgresql://localhost:5432/makers_test}")
@AutoConfigureMockMvc
@Transactional
class MarketplaceTests {
    private static final String PROFILES = "/api/profiles";
    private static final String LISTINGS = "/api/listings";

    @Autowired
    MockMvc api;

    @Autowired
    ObjectMapper json;

    private JsonNode send(MockHttpServletRequestBuilder request, int expected) throws Exception {
        var result = api.perform(request).andExpect(status().is(expected)).andReturn();
        JsonNode body = json.readTree(result.getResponse().getContentAsByteArray());
        if (expected >= 400) {
            assertThat(body.get("status").asInt()).isEqualTo(expected);
            assertThat(body.get("path").asString()).isEqualTo(result.getRequest().getRequestURI());
            assertThat(body.get("message").asString()).isNotBlank();
            assertThat(body.get("errors").isObject()).isTrue();
        }
        return body;
    }

    private String profile(String email, String... tags) {
        return json.writeValueAsString(Map.of("shopName", " Clay Studio ", "email", email,
                "description", "Makes ceramic kitchenware", "tags", tags));
    }

    private String listing(long owner, String... tags) {
        return json.writeValueAsString(Map.of("name", "Glazed tea mug", "ownerId", owner,
                "description", "Handmade blue stoneware mug", "tags", tags));
    }

    private long create(String route, String body) throws Exception {
        return send(post(route).contentType(APPLICATION_JSON).content(body), 201).get("id").asLong();
    }

    @Test
    void allFiveCollectionsFilterBeforePagingAndCountDistinctIds() throws Exception {
        long owner = create(PROFILES, profile("clay@example.test", "ceramics", "CERAMICS"));
        long other = create(PROFILES, profile("wood@example.test", "wood"));
        long third = create(PROFILES, profile("pottery@example.test", " ceramics "));
        long mug = create(LISTINGS, listing(owner, "ceramics", "CERAMICS"));
        long bowl = create(LISTINGS, listing(other, "wood"));
        long cup = create(LISTINGS, listing(owner, "ceramics"));

        checkPages(PROFILES, owner, other, third);
        checkPages(LISTINGS, mug, bowl, cup);
        checkPages(PROFILES + "/search?tag=CeRaMiCs", owner, third);
        checkPages(LISTINGS + "/search?tag=Ceramics", mug, cup);
        checkPages(LISTINGS + "/by-owner/" + owner, mug, cup);
        checkPages(LISTINGS + "/by-owner/" + third);
        checkPages(PROFILES + "/search?tag=ceram");
        checkPages(LISTINGS + "/search?tag=missing");
    }

    private void checkPages(String route, long... ids) throws Exception {
        JsonNode page = send(get(route), 200);
        assertThat(page.get("size").asInt()).isEqualTo(10);
        assertThat(page.get("page").asInt()).isZero();
        assertThat(page.get("content").size()).isEqualTo(ids.length);
        for (int i = 0; i <= ids.length; i++) {
            page = send(get(route).param("page", String.valueOf(i)).param("size", "1"), 200);
            assertThat(page.get("page").asInt()).isEqualTo(i);
            assertThat(page.get("size").asInt()).isOne();
            assertThat(page.get("totalElements").asLong()).isEqualTo(ids.length);
            assertThat(page.get("totalPages").asInt()).isEqualTo(ids.length);
            assertThat(page.get("first").asBoolean()).isEqualTo(i == 0);
            assertThat(page.get("last").asBoolean()).isEqualTo(i >= ids.length - 1);
            if (i == ids.length) {
                assertThat(page.get("content").size()).isZero();
            } else {
                assertThat(page.get("content").get(0).get("id").asLong()).isEqualTo(ids[i]);
            }
        }
    }

    @Test
    void replacementsAndPatchesPreserveIdsAndValidateBeforeSaving() throws Exception {
        long owner = create(PROFILES, profile("clay@example.test", "ceramics"));
        long product = create(LISTINGS, listing(owner, "drinkware"));
        checkUpdates(PROFILES, owner, profile("new@example.test", "art"), "shopName");
        checkUpdates(LISTINGS, product, listing(owner, "art"), "name");
    }

    private void checkUpdates(String route, long id, String replacement, String name) throws Exception {
        String path = route + "/" + id;
        JsonNode updated = send(put(path).contentType(APPLICATION_JSON).content(replacement), 200);
        assertThat(updated.get("id").asLong()).isEqualTo(id);
        assertThat(updated.get("tags").get(0).asString()).isEqualTo("art");
        assertThat(send(patch(path).contentType(APPLICATION_JSON).content("{}"), 200)).isEqualTo(updated);
        JsonNode cleared = send(patch(path).contentType(APPLICATION_JSON).content("{\"tags\":[]}"), 200);
        assertThat(cleared.get("tags").size()).isZero();
        assertThat(cleared.get(name)).isEqualTo(updated.get(name));
        assertThat(cleared.get("description")).isEqualTo(updated.get("description"));

        for (String key : List.of(name, "description", "tags", route.equals(PROFILES) ? "email" : "ownerId")) {
            String data = "{\"" + key + "\":null}";
            JsonNode error = send(patch(path).contentType(APPLICATION_JSON).content(data), 400);
            assertThat(error.get("errors").has(key)).isTrue();
        }
        for (String data : List.of("{}", "{\"" + name + "\":\" x \"}", "{\"description\":\"tiny\"}")) {
            send(post(route).contentType(APPLICATION_JSON).content(data), 400);
            send(put(path).contentType(APPLICATION_JSON).content(data), 400);
        }
        for (String data : List.of("{\"" + name + "\":\" x \"}", "{\"description\":\"tiny\"}",
                "{\"tags\":[null]}", "{\"tags\":[\"  \"]}", "{\"tags\":[42]}",
                json.writeValueAsString(Map.of("tags", java.util.Collections.nCopies(11, "same"))))) {
            assertThat(send(patch(path).contentType(APPLICATION_JSON).content(data), 400)
                    .get("errors").size()).isPositive();
        }
        assertThat(send(get(path), 200)).isEqualTo(cleared);
    }

    @Test
    void missingRecordsAndDuplicateEmailDoNotChangeSavedValues() throws Exception {
        long id = create(PROFILES, profile("clay@example.test"));
        String path = PROFILES + "/" + id;
        JsonNode saved = send(get(path), 200);
        create(PROFILES, profile("other@example.test"));
        send(post(PROFILES).contentType(APPLICATION_JSON).content(profile("CLAY@example.test")), 409);
        send(put(path).contentType(APPLICATION_JSON).content(profile("Other@example.test")), 409);
        send(patch(path).contentType(APPLICATION_JSON).content("{\"email\":\"other@example.test\"}"), 409);
        assertThat(send(get(path), 200)).isEqualTo(saved);
        send(get(PROFILES + "/99999999"), 404);
        send(get(LISTINGS + "/99999999"), 404);
        send(get(LISTINGS + "/by-owner/99999999"), 404);
        send(post(LISTINGS).contentType(APPLICATION_JSON).content(listing(99999999)), 404);
        long product = create(LISTINGS, listing(id));
        String item = LISTINGS + "/" + product;
        send(patch(item).contentType(APPLICATION_JSON).content("{\"ownerId\":99999999}"), 404);
        assertThat(send(get(item), 200).get("ownerId").asLong()).isEqualTo(id);
    }

    @Test
    void rejectsMalformedRequestsAndKeepsHttpStatuses() throws Exception {
        for (String route : List.of(PROFILES, LISTINGS)) {
            for (String suffix : List.of("/0", "/abc", "?page=-1", "?size=0", "?size=101", "?size=abc",
                    "/search", "/search?tag=", "/search?tag=" + "a".repeat(41))) {
                assertThat(send(get(route + suffix), 400).get("errors").size()).isPositive();
            }
            send(post(route).contentType(APPLICATION_JSON).content("{"), 400);
            send(delete(route), 405);
            send(post(route).contentType("text/plain").content("text"), 415);
        }
        send(get(LISTINGS + "/by-owner/-1"), 400);
        for (String value : List.of("0", "-2", "1.5", "\"3\"")) {
            send(patch(LISTINGS + "/1").contentType(APPLICATION_JSON)
                    .content("{\"ownerId\":" + value + "}"), 400);
        }
    }

    @Test
    void validationUsesTrimmedLengthsAndRejectsExcessValues() throws Exception {
        String tag = "x".repeat(40);
        long id = create(PROFILES, profile("clay@example.test", " " + tag + " "));
        String path = PROFILES + "/" + id;
        JsonNode found = send(get(PROFILES + "/search").param("tag", " " + tag + " "), 200);
        assertThat(found.get("totalElements").asLong()).isOne();
        String longest = json.writeValueAsString(Map.of(
                "shopName", " " + "a".repeat(100) + " ", "description", "b".repeat(1000)));
        JsonNode saved = send(patch(path).contentType(APPLICATION_JSON).content(longest), 200);
        assertThat(saved.get("shopName").asString()).hasSize(100);
        for (Object invalid : List.of(Map.of("shopName", "x".repeat(101)),
                Map.of("tags", List.of(tag + "x")), Map.of("description", "d".repeat(1001)),
                Map.of("email", "bad"), Map.of("email", "x".repeat(255)), Map.of("shopName", 123))) {
            send(patch(path).contentType(APPLICATION_JSON).content(json.writeValueAsString(invalid)), 400);
        }
        assertThat(send(get(path), 200)).isEqualTo(saved);
        JsonNode far = send(get(PROFILES + "?page=2147483647&size=100"), 200);
        assertThat(far.get("totalElements").asLong()).isOne();
        assertThat(far.get("content").size()).isZero();
    }

    @RestController
    static class FailingController {
        @GetMapping("/failure")
        public String fail() {
            throw new IllegalStateException("Private failure details");
        }
    }

    @Test
    void unexpectedFailuresHaveASafeResponse() throws Exception {
        MockMvc isolated = MockMvcBuilders.standaloneSetup(new FailingController())
                .setControllerAdvice(new GlobalExceptionHandler()).build();
        isolated.perform(get("/failure"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().json("""
                        {"status":500,"message":"Internal server error","path":"/failure","errors":{}}
                        """, org.springframework.test.json.JsonCompareMode.STRICT));
    }
}
