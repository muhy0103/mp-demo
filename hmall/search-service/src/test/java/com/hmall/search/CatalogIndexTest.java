package com.hmall.search;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hmall.api.dto.ItemIndexSnapshot;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class CatalogIndexTest {
    private final RestTemplate http = new RestTemplate();
    private final MockRestServiceServer server = MockRestServiceServer.createServer(http);
    private final ObjectMapper mapper = new ObjectMapper();
    private final ElasticCatalog index = new ElasticCatalog(http, mapper, "http://es:9200", "items");

    @Test
    void staleBulkWritesCannotRestoreADeletedItem() {
        ItemIndexSnapshot removed = new ItemIndexSnapshot();
        removed.setId(15L);
        removed.setRevision(5L);
        removed.setStatus(3);
        removed.setName("秘密");
        server.expect(requestTo("http://es:9200/items/_bulk"))
                .andExpect(req -> {
                    String ndjson = ((org.springframework.mock.http.client.MockClientHttpRequest) req).getBodyAsString();
                    String[] lines = ndjson.split("\n");
                    assertTrue(ndjson.endsWith("\n"));
                    assertEquals(5L, mapper.readTree(lines[0]).at("/index/version").longValue());
                    assertEquals("external_gte", mapper.readTree(lines[0]).at("/index/version_type").textValue());
                    assertEquals(3, mapper.readTree(lines[1]).get("status").intValue());
                    assertFalse(mapper.readTree(lines[1]).has("suggestion"));
                    assertFalse(mapper.readTree(lines[1]).has("name"));
                })
                .andRespond(withSuccess("{\"errors\":true,\"items\":[{\"index\":{\"status\":409,\"error\":"
                        + "{\"type\":\"version_conflict_engine_exception\"}}}]}", MediaType.APPLICATION_JSON));
        index.write(List.of(removed));
        server.verify();
    }

    @Test
    void retryableBulkItemFailurePropagatesForRedelivery() {
        ItemIndexSnapshot item = new ItemIndexSnapshot();
        item.setId(1L);
        item.setStatus(1);
        item.setRevision(2L);
        item.setName("小米");
        server.expect(requestTo("http://es:9200/items/_bulk")).andRespond(withSuccess(
                "{\"errors\":true,\"items\":[{\"index\":{\"status\":429,\"error\":{\"type\":\"es_rejected_execution_exception\"}}}]}",
                MediaType.APPLICATION_JSON));
        assertThrows(IllegalStateException.class, () -> index.write(List.of(item)));
        server.verify();
    }
}
