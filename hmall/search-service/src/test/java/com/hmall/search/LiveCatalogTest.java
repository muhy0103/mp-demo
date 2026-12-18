package com.hmall.search;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hmall.api.dto.ItemIndexSnapshot;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** 设置 HMALL_ES_TEST_URL 后在独立临时索引上验证 ES 与 IK。 */
@EnabledIfEnvironmentVariable(named = "HMALL_ES_TEST_URL", matches = ".+")
class LiveCatalogTest {
    @Test
    void chineseSearchFacetsSuggestionsAndConcurrentShelfChanges() {
        String url = System.getenv("HMALL_ES_TEST_URL");
        String indexName = "hmall-search-test-" + UUID.randomUUID();
        RestTemplate http = new RestTemplate();
        ObjectMapper json = new ObjectMapper();
        ElasticCatalog index = new ElasticCatalog(http, json, url, indexName);
        CatalogSearch catalog = new CatalogSearch(index);
        index.ensureIndex();
        try {
            ItemIndexSnapshot phone = new ItemIndexSnapshot();
            phone.setId(1L);
            phone.setRevision(1L);
            phone.setName("小米 <b>智能手机</b>");
            phone.setCategory("手机");
            phone.setBrand("小米");
            phone.setPrice(199900);
            phone.setStatus(1);
            phone.setIsAD(true);
            index.write(List.of(phone));
            index.refresh();

            SearchParameters p = new SearchParameters();
            p.setKey("手机");
            p.setMinPrice(199900);
            p.setMaxPrice(199900);
            JsonNode result = json.valueToTree(catalog.list(p));
            assertEquals(1, result.path("total").intValue());
            assertTrue(result.at("/list/0/name").asText().contains("<em>"));
            assertTrue(result.at("/list/0/name").asText().contains("&lt;b&gt;"));
            assertTrue(result.at("/list/0/isAD").asBoolean());
            assertEquals(List.of("小米"), catalog.filters(p).get("brand"));
            assertTrue(catalog.suggestions("小").contains("小米"));

            ItemIndexSnapshot removed = new ItemIndexSnapshot();
            removed.setId(1L);
            removed.setRevision(2L);
            removed.setStatus(3);
            index.write(List.of(removed));
            index.write(List.of(phone)); // 较早的导入批次在删除之后到达。
            index.refresh();
            assertEquals(0L, catalog.list(p).get("total"));
            assertTrue(catalog.suggestions("小").isEmpty());
        } finally {
            http.delete(url + "/" + indexName);
        }
    }
}
