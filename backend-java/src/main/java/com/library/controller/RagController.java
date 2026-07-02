package com.library.controller;

import com.library.dto.RagRequest;
import com.library.dto.RagResponse;
import com.library.dto.SearchResult;
import com.library.model.Book;
import com.library.repository.BookRepository;
import com.library.service.RagService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * RAG 检索增强问答控制器
 * 在「语义检索 + 知识图谱扩展」基础上，由 LLM 生成带引用的自然语言回答
 */
@RestController
@RequestMapping("/rag")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class RagController {

    private final RagService ragService;
    private final BookRepository bookRepository;

    /**
     * RAG 问答（图谱增强）
     * 与多模态 Agent 复用同一套检索逻辑，保证两处召回一致
     */
    @PostMapping
    public RagResponse ask(@RequestBody RagRequest request) {
        int limit = request.getLimit() == null ? 5 : request.getLimit();
        RagService.RagResult result = ragService.askWithGraph(request.getQuestion(), limit);
        RagResponse resp = result.response();
        resp.setQuestion(request.getQuestion());

        // 把命中的上下文图书回填为 sources（带命中/关联原因），供前端展示引用来源
        Map<Long, Book> byId = bookRepository.findAllById(result.contextIds()).stream()
                .collect(Collectors.toMap(Book::getId, b -> b));
        List<SearchResult> sources = new ArrayList<>();
        for (Long id : result.contextIds()) {
            Book b = byId.get(id);
            if (b == null) continue;
            String reason = result.expansion().getOrDefault(id, "检索命中");
            sources.add(SearchResult.builder()
                    .title(b.getTitle())
                    .author(b.getAuthor())
                    .category(b.getCategory())
                    .summary(reason)
                    .build());
        }
        resp.setSources(sources);
        return resp;
    }

    /**
     * 流式问答第一步：只返回「检索 + 知识图谱扩展」的上下文、来源与子图（秒回，不调 LLM）。
     * 前端拿到 contextBooks 后，直连 AI 服务的流式端点逐字获取答案。
     */
    @PostMapping("/context")
    public RagService.ContextResult context(@RequestBody RagRequest request) {
        int limit = request.getLimit() == null ? 5 : request.getLimit();
        return ragService.retrieveContext(request.getQuestion(), limit);
    }
}
