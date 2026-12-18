package com.hmall.search;

import com.hmall.common.exception.BadRequestException;
import lombok.Data;
import org.springframework.util.StringUtils;

import java.util.*;

@Data
public class SearchParameters {
    private String key;
    private String brand;
    private String category;
    private Integer minPrice;
    private Integer maxPrice;
    private int pageNo = 1;
    private int pageSize = 20;
    private String sortBy;
    private Boolean isAsc = false;

    int offset() {
        if (pageNo < 1 || pageSize < 1 || pageSize > 100 || ((long) pageNo * pageSize) > 10000) {
            throw new BadRequestException("页码和每页条数必须为正数，每页最多 100 条，最多翻阅前 10000 条");
        }
        return (pageNo - 1) * pageSize;
    }

    List<Map<String, String>> sorting() {
        String field = StringUtils.hasText(sortBy) ? sortBy : "_score";
        if (!Set.of("_score", "price", "sold").contains(field)) {
            throw new BadRequestException("排序字段仅支持 price、sold");
        }
        String direction = !"_score".equals(field) && Boolean.TRUE.equals(isAsc) ? "asc" : "desc";
        return List.of(Map.of(field, direction), Map.of("id", "asc"));
    }

    Map<String, Object> query() {
        List<Map<String, Object>> filters = new ArrayList<>();
        filters.add(Map.of("term", Map.of("status", 1)));
        if (StringUtils.hasText(category)) {
            filters.add(Map.of("term", Map.of("category", category.trim())));
        }
        if (StringUtils.hasText(brand)) {
            filters.add(Map.of("term", Map.of("brand", brand.trim())));
        }
        if (minPrice != null || maxPrice != null) {
            if ((minPrice != null && minPrice < 0) || (maxPrice != null && maxPrice < 0)
                    || (minPrice != null && maxPrice != null && minPrice > maxPrice)) {
                throw new BadRequestException("价格范围无效，金额单位为分");
            }
            Map<String, Integer> bounds = new LinkedHashMap<>();
            if (minPrice != null) {
                bounds.put("gte", minPrice);
            }
            if (maxPrice != null) {
                bounds.put("lte", maxPrice);
            }
            filters.add(Map.of("range", Map.of("price", bounds)));
        }
        Map<String, Object> bool = new LinkedHashMap<>();
        bool.put("filter", filters);
        if (StringUtils.hasText(key)) {
            bool.put("must", Map.of("multi_match", Map.of("query", key.trim(),
                    "fields", List.of("name^3", "brand.text^2", "category.text"))));
        }
        return Map.of("bool", bool);
    }
}
