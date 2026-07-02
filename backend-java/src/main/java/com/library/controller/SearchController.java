package com.library.controller;

import com.library.dto.SearchRequest;
import com.library.dto.SearchResult;
import com.library.service.SearchService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 自然语言检索控制器
 */
@RestController
@RequestMapping("/search")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class SearchController {

    private final SearchService searchService;

    /**
     * 自然语言检索图书
     * 基于 LangChain 的语义搜索
     */
    @GetMapping
    public List<SearchResult> searchBooks(
            @RequestParam String q,
            @RequestParam(defaultValue = "8") Integer limit
    ) {
        return searchService.semanticSearch(q, limit);
    }
}
