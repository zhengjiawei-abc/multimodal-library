package com.library.service;

import com.library.dto.GraphData;
import com.library.dto.RagResponse;
import com.library.dto.SearchResult;
import com.library.model.Book;
import com.library.repository.BookRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * RAG 检索增强问答服务
 * 流程：检索（复用 SearchService）→ 生成（调用 Python AI 服务）
 * 增强：askWithGraph 在检索后用知识图谱扩展上下文，并返回关系子图
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RagService {

    private final SearchService searchService;
    private final AIServiceClient aiServiceClient;
    private final BookRepository bookRepository;
    private final KnowledgeGraphService graphService;

    /**
     * RAG 问答
     * @param question 用户问题
     * @param limit    检索召回的图书数量上限
     */
    public RagResponse answer(String question, int limit) {
        // 1. 检索：用语义搜索召回相关图书作为上下文
        List<SearchResult> retrieved = searchService.semanticSearch(question, limit);

        // 2. 组装上下文，调用 AI 服务生成回答
        List<Map<String, Object>> contextBooks = new ArrayList<>();
        for (SearchResult r : retrieved) {
            Map<String, Object> book = new LinkedHashMap<>();
            book.put("title", r.getTitle() == null ? "" : r.getTitle());
            book.put("author", r.getAuthor() == null ? "" : r.getAuthor());
            book.put("category", r.getCategory() == null ? "" : r.getCategory());
            book.put("summary", r.getSummary() == null ? "" : r.getSummary());
            contextBooks.add(book);
        }

        Map<String, Object> aiResult = aiServiceClient.ragGenerate(question, contextBooks);

        // AI 服务不可用时降级：直接基于检索结果在本地生成回答，避免整个接口 500
        if (aiResult == null) {
            return RagResponse.builder()
                    .question(question)
                    .answer(buildLocalAnswer(question, retrieved))
                    .sources(retrieved)
                    .usedContext(retrieved.size())
                    .mock(true)
                    .build();
        }

        String answer = aiResult.get("answer") == null ? "" : aiResult.get("answer").toString();
        Object usedCtx = aiResult.get("used_context");
        Object mock = aiResult.get("mock");

        return RagResponse.builder()
                .question(question)
                .answer(answer)
                .sources(retrieved)
                .usedContext(usedCtx instanceof Number ? ((Number) usedCtx).intValue() : retrieved.size())
                .mock(mock instanceof Boolean ? (Boolean) mock : null)
                .build();
    }

    /**
     * 本地降级回答：AI 服务不可用时，依据检索命中的图书拼出确定性文本
     */
    private String buildLocalAnswer(String question, List<SearchResult> retrieved) {
        if (retrieved == null || retrieved.isEmpty()) {
            return "馆藏中暂未检索到与该问题相关的图书，建议换个关键词再试。";
        }
        List<SearchResult> top = retrieved.subList(0, Math.min(3, retrieved.size()));
        StringBuilder titles = new StringBuilder();
        for (int i = 0; i < top.size(); i++) {
            if (i > 0) titles.append("、");
            titles.append("《").append(top.get(i).getTitle()).append("》");
        }
        SearchResult first = top.get(0);
        StringBuilder sb = new StringBuilder();
        sb.append("围绕「").append(question).append("」，馆藏中较相关的有 ").append(titles).append("。");
        sb.append("其中《").append(first.getTitle()).append("》");
        if (first.getAuthor() != null && !first.getAuthor().isEmpty()) {
            sb.append("由").append(first.getAuthor()).append("所著，");
        }
        if (first.getSummary() != null && !first.getSummary().isEmpty()) {
            sb.append(first.getSummary());
        } else {
            sb.append("可作为首选阅读。");
        }
        sb.append(" 以上结论均依据下方引用的馆藏图书。");
        return sb.toString();
    }

    // ==================== 图谱增强 RAG ====================

    /**
     * 图谱增强问答：检索种子 -> 知识图谱扩展上下文 -> 生成 -> 返回回答 + 关系子图
     * 供多模态 Agent 调用。
     */
    public RagResult askWithGraph(String question, int topK) {
        List<Book> allBooks = bookRepository.findAll();
        Map<Long, Book> byId = allBooks.stream()
                .collect(Collectors.toMap(Book::getId, b -> b));
        Map<String, Book> byTitle = allBooks.stream()
                .collect(Collectors.toMap(Book::getTitle, b -> b, (a, b) -> a));

        // 1. 检索种子
        LinkedHashSet<Long> seedIds = new LinkedHashSet<>();
        for (SearchResult r : searchService.semanticSearch(question, topK)) {
            Book b = byTitle.get(r.getTitle());
            if (b != null) seedIds.add(b.getId());
        }
        if (seedIds.isEmpty()) {
            allBooks.stream()
                    .sorted((a, b) -> Integer.compare(
                            b.getBorrowCount() == null ? 0 : b.getBorrowCount(),
                            a.getBorrowCount() == null ? 0 : a.getBorrowCount()))
                    .limit(Math.min(3, topK))
                    .forEach(b -> seedIds.add(b.getId()));
        }

        // 2. 知识图谱扩展
        LinkedHashMap<Long, String> expansion = new LinkedHashMap<>();
        for (Long seedId : new ArrayList<>(seedIds)) {
            graphService.relatedBooks(seedId, 2).forEach((relId, reason) -> {
                if (!seedIds.contains(relId)) expansion.putIfAbsent(relId, reason);
            });
        }

        LinkedHashSet<Long> contextIds = new LinkedHashSet<>(seedIds);
        contextIds.addAll(expansion.keySet());

        // 3. 组装上下文并生成
        List<Map<String, Object>> contextBooks = new ArrayList<>();
        for (Long id : contextIds) {
            Book b = byId.get(id);
            if (b == null) continue;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("title", b.getTitle());
            m.put("author", b.getAuthor() == null ? "" : b.getAuthor());
            m.put("category", b.getCategory() == null ? "" : b.getCategory());
            m.put("summary", b.getSummary() == null ? "" : b.getSummary());
            contextBooks.add(m);
        }

        Map<String, Object> aiResult = contextBooks.isEmpty()
                ? null : aiServiceClient.ragGenerate(question, contextBooks);

        RagResponse resp;
        if (aiResult != null && aiResult.get("answer") != null) {
            Object usedCtx = aiResult.get("used_context");
            Object mock = aiResult.get("mock");
            resp = RagResponse.builder()
                    .question(question)
                    .answer(String.valueOf(aiResult.get("answer")))
                    .usedContext(usedCtx instanceof Number n ? n.intValue() : contextBooks.size())
                    .mock(mock instanceof Boolean b ? b : Boolean.FALSE)
                    .build();
        } else {
            resp = RagResponse.builder()
                    .question(question)
                    .answer(buildGraphAnswer(question, contextIds, expansion, byId))
                    .usedContext(contextIds.size())
                    .mock(true)
                    .build();
        }

        GraphData graph = graphService.subgraphForBooks(contextIds);
        return new RagResult(resp, graph, contextIds, expansion);
    }

    private String buildGraphAnswer(String question, LinkedHashSet<Long> contextIds,
                                    LinkedHashMap<Long, String> expansion, Map<Long, Book> byId) {
        if (contextIds.isEmpty()) {
            return "馆藏中暂未检索到与该问题相关的图书，换个关键词再试试。";
        }
        List<Long> ids = new ArrayList<>(contextIds);
        Book top = byId.get(ids.get(0));
        StringBuilder sb = new StringBuilder();
        sb.append("围绕「").append(question).append("」，馆藏中较相关的有 ");
        sb.append(ids.stream().limit(3).map(id -> "《" + byId.get(id).getTitle() + "》")
                .collect(Collectors.joining("、"))).append("。");
        if (top != null && top.getSummary() != null && !top.getSummary().isBlank()) {
            sb.append("其中《").append(top.getTitle()).append("》").append(top.getSummary()).append("。");
        }
        expansion.entrySet().stream().findFirst().ifPresent(en ->
                sb.append("通过知识图谱还关联到《").append(byId.get(en.getKey()).getTitle())
                        .append("》（").append(en.getValue()).append("）。"));
        return sb.toString();
    }

    /** 图谱增强问答的聚合返回 */
    public record RagResult(RagResponse response, GraphData graph,
                            LinkedHashSet<Long> contextIds, LinkedHashMap<Long, String> expansion) {}

    // ==================== 流式：检索+图谱（不含生成） ====================

    /**
     * 只做「检索 + 知识图谱扩展」，返回上下文、来源与子图，不调用 LLM。
     * 供流式问答第一步（秒回上下文），生成交由前端直连流式端点完成。
     */
    public ContextResult retrieveContext(String question, int topK) {
        List<Book> allBooks = bookRepository.findAll();
        Map<Long, Book> byId = allBooks.stream()
                .collect(Collectors.toMap(Book::getId, b -> b));
        Map<String, Book> byTitle = allBooks.stream()
                .collect(Collectors.toMap(Book::getTitle, b -> b, (a, b) -> a));

        LinkedHashSet<Long> seedIds = new LinkedHashSet<>();
        for (SearchResult r : searchService.semanticSearch(question, topK)) {
            Book b = byTitle.get(r.getTitle());
            if (b != null) seedIds.add(b.getId());
        }
        if (seedIds.isEmpty()) {
            allBooks.stream()
                    .sorted((a, b) -> Integer.compare(
                            b.getBorrowCount() == null ? 0 : b.getBorrowCount(),
                            a.getBorrowCount() == null ? 0 : a.getBorrowCount()))
                    .limit(Math.min(3, topK))
                    .forEach(b -> seedIds.add(b.getId()));
        }

        LinkedHashMap<Long, String> expansion = new LinkedHashMap<>();
        for (Long seedId : new ArrayList<>(seedIds)) {
            graphService.relatedBooks(seedId, 2).forEach((relId, reason) -> {
                if (!seedIds.contains(relId)) expansion.putIfAbsent(relId, reason);
            });
        }

        LinkedHashSet<Long> contextIds = new LinkedHashSet<>(seedIds);
        contextIds.addAll(expansion.keySet());

        List<Map<String, Object>> contextBooks = new ArrayList<>();
        List<SearchResult> sources = new ArrayList<>();
        for (Long id : contextIds) {
            Book b = byId.get(id);
            if (b == null) continue;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("title", b.getTitle());
            m.put("author", b.getAuthor() == null ? "" : b.getAuthor());
            m.put("category", b.getCategory() == null ? "" : b.getCategory());
            m.put("summary", b.getSummary() == null ? "" : b.getSummary());
            contextBooks.add(m);
            sources.add(SearchResult.builder()
                    .title(b.getTitle())
                    .author(b.getAuthor())
                    .category(b.getCategory())
                    .summary(b.getSummary())
                    .build());
        }

        GraphData graph = graphService.subgraphForBooks(contextIds);
        return new ContextResult(question, contextBooks, sources, graph);
    }

    /** 流式问答第一步的返回：上下文书、来源、子图 */
    public record ContextResult(String question,
                                List<Map<String, Object>> contextBooks,
                                List<SearchResult> sources,
                                GraphData graph) {}
}
