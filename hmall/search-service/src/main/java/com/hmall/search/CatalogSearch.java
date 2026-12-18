package com.hmall.search;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.util.HtmlUtils;

import java.util.*;

@Service
public class CatalogSearch {
    private final ElasticCatalog index;

    public CatalogSearch(ElasticCatalog index) {
        this.index = index;
    }

    public Map<String, Object> list(SearchParameters parameters) {
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("from", parameters.offset());
        request.put("size", parameters.getPageSize());
        request.put("track_total_hits", true);
        request.put("query", parameters.query());
        request.put("sort", parameters.sorting());
        request.put("_source", Map.of("excludes", List.of("suggestion")));
        if (StringUtils.hasText(parameters.getKey())) {
            request.put("highlight", Map.of("encoder", "html", "fields",
                    Map.of("name", Map.of("number_of_fragments", 0))));
        }
        JsonNode hits = index.search(request).path("hits");
        List<ObjectNode> items = new ArrayList<>();
        for (JsonNode hit : hits.path("hits")) {
            ObjectNode item = (ObjectNode) hit.get("_source");
            String raw = item.path("name").asText();
            item.put("rawName", raw);
            item.put("name", hit.at("/highlight/name/0").asText(HtmlUtils.htmlEscape(raw, "UTF-8")));
            items.add(item);
        }
        long total = hits.at("/total/value").asLong();
        long pages = (total + parameters.getPageSize() - 1) / parameters.getPageSize();
        return Map.of("total", total, "pages", pages, "list", items);
    }

    public Map<String, List<String>> filters(SearchParameters parameters) {
        Map<String, Object> aggregations = new LinkedHashMap<>();
        for (String field : List.of("category", "brand")) {
            aggregations.put(field, Map.of("terms", Map.of("field", field, "size", 100)));
        }
        JsonNode result = index.search(Map.of("size", 0, "query", parameters.query(), "aggs", aggregations));
        Map<String, List<String>> groups = new LinkedHashMap<>();
        for (String field : aggregations.keySet()) {
            List<String> keys = new ArrayList<>();
            for (JsonNode bucket : result.at("/aggregations/" + field + "/buckets")) {
                keys.add(bucket.path("key").asText());
            }
            groups.put(field, keys);
        }
        return groups;
    }

    public List<String> suggestions(String key) {
        if (!StringUtils.hasText(key)) {
            return Collections.emptyList();
        }
        Map<String, Object> completion = Map.of("field", "suggestion", "size", 10, "skip_duplicates", true);
        Map<String, Object> products = Map.of("prefix", key.trim(), "completion", completion);
        JsonNode result = index.search(Map.of("size", 0, "_source", false, "suggest", Map.of("products", products)));
        List<String> suggestions = new ArrayList<>();
        for (JsonNode option : result.at("/suggest/products/0/options")) {
            suggestions.add(option.path("text").asText());
        }
        return suggestions;
    }
}
