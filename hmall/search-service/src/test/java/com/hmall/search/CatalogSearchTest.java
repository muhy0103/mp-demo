package com.hmall.search;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class CatalogSearchTest {
    private final RestTemplate http = new RestTemplate();
    private final MockRestServiceServer server = MockRestServiceServer.createServer(http);
    private final ObjectMapper mapper = new ObjectMapper();
    private final CatalogSearch catalog = new CatalogSearch(new ElasticCatalog(http, mapper, "http://es:9200", "items"));

    @Test
    void filtersAndPaginatesByCentsAndRendersSafeNames() {
        SearchParameters p = new SearchParameters();
        p.setKey("手机");
        p.setCategory("手机");
        p.setBrand("小米");
        p.setMinPrice(10000);
        p.setMaxPrice(29900);
        p.setPageNo(2);
        p.setPageSize(2);
        p.setSortBy("price");
        p.setIsAsc(true);
        server.expect(requestTo("http://es:9200/items/_search"))
                .andExpect(jsonPath("$.from").value(2))
                .andExpect(jsonPath("$.query.bool.filter[0].term.status").value(1))
                .andExpect(jsonPath("$.query.bool.filter[1].term.category").value("手机"))
                .andExpect(jsonPath("$.query.bool.filter[2].term.brand").value("小米"))
                .andExpect(jsonPath("$.query.bool.filter[3].range.price.gte").value(10000))
                .andExpect(jsonPath("$.query.bool.filter[3].range.price.lte").value(29900))
                .andExpect(jsonPath("$.sort[0].price").value("asc"))
                .andExpect(jsonPath("$.highlight.encoder").value("html"))
                .andRespond(withSuccess("{\"hits\":{\"total\":{\"value\":4},\"hits\":["
                        + "{\"_source\":{\"name\":\"<img>手机\"},\"highlight\":{\"name\":[\"&lt;img&gt;<em>手机</em>\"]}},"
                        + "{\"_source\":{\"name\":\"<b>小米</b>\"}}]}}", MediaType.APPLICATION_JSON));
        JsonNode page = mapper.valueToTree(catalog.list(p));
        assertEquals(4, page.get("total").asInt());
        assertEquals(2, page.get("pages").asInt());
        assertEquals("<img>手机", page.at("/list/0/rawName").textValue());
        assertEquals("&lt;img&gt;<em>手机</em>", page.at("/list/0/name").textValue());
        assertEquals("&lt;b&gt;小米&lt;/b&gt;", page.at("/list/1/name").textValue());
        server.verify();
    }

    @Test
    void aggregatesMatchingBrandsAndCategories() {
        SearchParameters p = new SearchParameters();
        p.setKey("手机");
        server.expect(requestTo("http://es:9200/items/_search"))
                .andExpect(jsonPath("$.size").value(0))
                .andExpect(jsonPath("$.query.bool.must.multi_match.query").value("手机"))
                .andExpect(jsonPath("$.aggs.brand.terms.field").value("brand"))
                .andRespond(withSuccess("{\"aggregations\":{\"brand\":{\"buckets\":[{\"key\":\"华为\"}]},"
                        + "\"category\":{\"buckets\":[{\"key\":\"手机\"}]}}}", MediaType.APPLICATION_JSON));
        assertEquals(Map.of("brand", java.util.List.of("华为"), "category", java.util.List.of("手机")), catalog.filters(p));
        server.verify();
    }

    @Test
    void sendsCompletionPrefixAndReturnsPlainSuggestionStrings() {
        assertTrue(catalog.suggestions("  ").isEmpty());
        server.expect(requestTo("http://es:9200/items/_search"))
                .andExpect(jsonPath("$.suggest.products.prefix").value("小"))
                .andExpect(jsonPath("$.suggest.products.completion.skip_duplicates").value(true))
                .andRespond(withSuccess("{\"suggest\":{\"products\":[{\"options\":[{\"text\":\"小米\"}]}]}}", MediaType.APPLICATION_JSON));
        assertEquals(java.util.List.of("小米"), catalog.suggestions("小"));
        server.verify();
    }
}
