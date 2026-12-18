package com.hmall.search;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class SearchController {
    private final CatalogSearch catalog;
    private final CatalogSync sync;

    @GetMapping("/search/list")
    public Map<String, Object> list(SearchParameters parameters) {
        return catalog.list(parameters);
    }

    @PostMapping("/search/filters")
    public Map<String, List<String>> filters(@RequestBody SearchParameters parameters) {
        return catalog.filters(parameters);
    }

    @GetMapping("/search/suggestion")
    public List<String> suggestions(@RequestParam String key) {
        return catalog.suggestions(key);
    }

    @PostMapping("/internal/search/reindex")
    public Map<String, Long> importAll() {
        return Map.of("processed", sync.importAll());
    }
}
