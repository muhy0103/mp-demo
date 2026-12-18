package com.hmall.search;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.hmall.api.dto.ItemIndexSnapshot;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
public class ElasticCatalog {
    private final RestTemplate http;
    private final ObjectMapper json;
    private final String index;

    public ElasticCatalog(RestTemplate http, ObjectMapper json, @Value("${hm.search.url}") String url,
                          @Value("${hm.search.index:items}") String indexName) {
        this.http = http;
        this.json = json;
        if (!indexName.matches("[a-z0-9][a-z0-9_-]*")) {
            throw new IllegalArgumentException("商品索引名称无效");
        }
        this.index = url.replaceFirst("/+$", "") + "/" + indexName;
    }

    public void ensureIndex() {
        try {
            http.headForHeaders(index);
            return;
        } catch (HttpClientErrorException.NotFound missing) {
            // 仅在索引尚不存在时创建。
        }
        try (InputStream stream = new ClassPathResource("items-mapping.json").getInputStream()) {
            http.put(index, json.readTree(stream));
        } catch (HttpClientErrorException.BadRequest e) {
            if (!e.getResponseBodyAsString().contains("resource_already_exists_exception")) {
                throw e;
            }
        } catch (IOException e) {
            throw new IllegalStateException("无法读取商品索引映射", e);
        }
    }

    public JsonNode search(Map<String, Object> query) {
        return http.postForObject(index + "/_search", query, JsonNode.class);
    }

    public void refresh() {
        http.postForLocation(index + "/_refresh", null);
    }

    public void write(List<ItemIndexSnapshot> batch) {
        if (batch.isEmpty()) {
            return;
        }
        StringBuilder payload = new StringBuilder();
        for (ItemIndexSnapshot item : batch) {
            Map<String, Object> metadata = Map.of("_id", item.getId(), "version", item.getRevision(),
                    "version_type", "external_gte");
            try {
                payload.append(json.writeValueAsString(Map.of("index", metadata))).append('\n');
                payload.append(json.writeValueAsString(document(item))).append('\n');
            } catch (JsonProcessingException e) {
                throw new IllegalStateException("无法序列化商品 " + item.getId(), e);
            }
        }
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(new MediaType("application", "x-ndjson", StandardCharsets.UTF_8));
        JsonNode result = http.postForObject(index + "/_bulk", new HttpEntity<>(payload.toString(), headers), JsonNode.class);
        if (result == null || !result.path("items").isArray() || result.path("items").size() != batch.size()) {
            throw new IllegalStateException("Elasticsearch 批量写入返回不完整");
        }
        for (JsonNode entry : result.get("items")) {
            JsonNode action = entry.path("index");
            int status = action.path("status").asInt();
            if (status >= 200 && status < 300) {
                continue;
            }
            if (status == 409 && "version_conflict_engine_exception".equals(action.at("/error/type").asText())) {
                continue;
            }
            throw new IllegalStateException("商品索引写入失败 " + action);
        }
    }

    private ObjectNode document(ItemIndexSnapshot item) {
        if (!Integer.valueOf(1).equals(item.getStatus())) {
            // 物理删除和下架均保留版本，延迟到达的旧批次无法重新上架商品。
            return json.createObjectNode().put("id", item.getId()).put("status", item.getStatus());
        }
        ObjectNode doc = json.valueToTree(item);
        doc.remove("revision");
        Set<String> inputs = new LinkedHashSet<>();
        for (String value : new String[]{item.getBrand(), item.getCategory(), item.getName()}) {
            if (value != null) {
                String clean = value.replace('\u0000', ' ').replace('\u001e', ' ').replace('\u001f', ' ').trim();
                if (!clean.isEmpty()) {
                    inputs.add(clean);
                }
            }
        }
        doc.set("suggestion", json.valueToTree(inputs));
        return doc;
    }
}
