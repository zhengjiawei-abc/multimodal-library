package com.library.service;

import com.library.dto.SearchResult;
import com.library.model.Book;
import com.library.repository.BookRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 自然语言检索服务
 * 优先调用 AI 服务做向量语义检索（Embedding），
 * 不可用时退回基于关键词的相似度匹配。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SearchService {

    private final BookRepository bookRepository;
    private final AIServiceClient aiServiceClient;

    // 关键词映射表
    private static final Map<String, List<String>> ALIASES = Map.of(
            "江南", Arrays.asList("江南", "苏州", "南京", "杭州", "水乡"),
            "人工智能", Arrays.asList("AI", "机器学习", "深度学习", "神经网络"),
            "文学", Arrays.asList("小说", "诗歌", "散文", "文学作品"),
            "计算机", Arrays.asList("编程", "软件", "算法", "数据结构")
    );

    /**
     * 语义搜索：向量检索优先，关键词匹配兜底
     */
    public List<SearchResult> semanticSearch(String query, Integer limit) {
        List<Book> allBooks = bookRepository.findAll();
        if (allBooks.isEmpty()) {
            return Collections.emptyList();
        }

        List<SearchResult> vectorResults = tryVectorSearch(query, allBooks, limit);
        if (vectorResults != null) {
            return vectorResults;
        }

        return keywordSearch(query, allBooks, limit);
    }

    /**
     * 向量语义检索：调用 AI 服务对图书全集打分排序
     * @return 命中结果；AI 不可用或无结果时返回 null，交由关键词匹配兜底
     */
    @SuppressWarnings("unchecked")
    private List<SearchResult> tryVectorSearch(String query, List<Book> allBooks, Integer limit) {
        List<Map<String, Object>> payload = allBooks.stream()
                .map(b -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", b.getId());
                    m.put("title", b.getTitle() == null ? "" : b.getTitle());
                    m.put("author", b.getAuthor() == null ? "" : b.getAuthor());
                    m.put("category", b.getCategory() == null ? "" : b.getCategory());
                    m.put("summary", b.getSummary() == null ? "" : b.getSummary());
                    return m;
                })
                .collect(Collectors.toList());

        Map<String, Object> resp = aiServiceClient.vectorSearch(query, payload, limit);
        if (resp == null) {
            return null;
        }

        Object method = resp.get("method");
        Object hitsObj = resp.get("hits");
        if (!"embedding".equals(method) || !(hitsObj instanceof List)) {
            return null; // fallback 模式
        }

        List<Map<String, Object>> hits = (List<Map<String, Object>>) hitsObj;
        if (hits.isEmpty()) {
            return null;
        }

        Map<Long, Book> byId = allBooks.stream()
                .collect(Collectors.toMap(Book::getId, b -> b, (a, b) -> a));

        List<SearchResult> results = new ArrayList<>();
        for (Map<String, Object> hit : hits) {
            Object idObj = hit.get("id");
            Object scoreObj = hit.get("score");
            if (!(idObj instanceof Number)) continue;

            Book book = byId.get(((Number) idObj).longValue());
            if (book == null) continue;

            double score = scoreObj instanceof Number ? ((Number) scoreObj).doubleValue() : 0.0;
            results.add(SearchResult.builder()
                    .title(book.getTitle())
                    .author(book.getAuthor())
                    .category(book.getCategory())
                    .summary(book.getSummary())
                    .score(score)
                    .build());
        }

        return results.isEmpty() ? null : results;
    }

    /**
     * 关键词相似度匹配（兜底）
     */
    private List<SearchResult> keywordSearch(String query, List<Book> allBooks, Integer limit) {
        return allBooks.stream()
                .map(book -> {
                    double score = calculateScore(query, book);
                    return SearchResult.builder()
                            .title(book.getTitle())
                            .author(book.getAuthor())
                            .category(book.getCategory())
                            .summary(book.getSummary())
                            .score(score)
                            .build();
                })
                .filter(result -> result.getScore() > 0.1)
                .sorted((a, b) -> Double.compare(b.getScore(), a.getScore()))
                .limit(limit)
                .collect(Collectors.toList());
    }

    /**
     * 计算相似度评分
     */
    private double calculateScore(String query, Book book) {
        double score = 0.0;
        query = query.toLowerCase();

        // 扩展查询词
        List<String> expandedQuery = expandQuery(query);

        // 标题匹配 (权重 0.5)
        for (String term : expandedQuery) {
            if (book.getTitle().toLowerCase().contains(term)) {
                score += 0.5;
            }
        }

        // 分类匹配 (权重 0.3)
        for (String term : expandedQuery) {
            if (book.getCategory().toLowerCase().contains(term)) {
                score += 0.3;
            }
        }

        // 摘要匹配 (权重 0.2)
        for (String term : expandedQuery) {
            if (book.getSummary() != null && book.getSummary().toLowerCase().contains(term)) {
                score += 0.2;
            }
        }

        return Math.min(score, 1.0);
    }

    /**
     * 查询词扩展：同义词 + CJK 2~3 字滑窗
     * 滑窗让「人工智能入门」这类长词也能命中较短的分类/标题字段，
     * 弥补同义词词典覆盖不足导致的召回为空。
     */
    private List<String> expandQuery(String query) {
        List<String> expanded = new ArrayList<>();
        expanded.add(query);

        // 添加同义词
        for (Map.Entry<String, List<String>> entry : ALIASES.entrySet()) {
            if (query.contains(entry.getKey())) {
                expanded.addAll(entry.getValue());
            }
        }

        // CJK n-gram：对去除停用字后的查询做 2~3 字滑窗
        String compact = query.replaceAll("[\\s，,。.、?？!！的了吗呢]", "");
        for (int n = 2; n <= 3; n++) {
            for (int i = 0; i + n <= compact.length(); i++) {
                String gram = compact.substring(i, i + n);
                if (!expanded.contains(gram)) {
                    expanded.add(gram);
                }
            }
        }

        return expanded;
    }
}
