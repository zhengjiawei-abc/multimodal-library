package com.library.service;

import com.library.dto.AgentRequest;
import com.library.dto.AgentResponse;
import com.library.dto.GraphData;
import com.library.dto.RagResponse;
import com.library.dto.SearchResult;
import com.library.model.Book;
import com.library.repository.BookRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 多模态智能体（Agent）服务
 *
 * 职责：理解用户输入（文本 + 可选封面图），路由到合适的「工具」并组织回答。
 *
 * 工具集：
 *   - VISION   ：有图片时，识别封面 -> 匹配馆藏
 *   - RELATED  ：关系推荐（"和X类似""还有什么推荐"）-> 走知识图谱
 *   - SEARCH   ：找书（"有没有""推荐""找一本"）-> 语义检索
 *   - RAG      ：知识型问答（"是什么""讲了什么""介绍下"）-> 图谱增强 RAG
 *
 * 无大模型 Key（mock）时，意图路由用确定性规则；配置 Key 后 Python 端会用真模型生成回答文本。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AgentService {

    private final SearchService searchService;
    private final RagService ragService;
    private final KnowledgeGraphService graphService;
    private final BookRepository bookRepository;
    private final AIServiceClient aiServiceClient;

    private static final List<String> RELATED_HINTS =
            List.of("类似", "相似", "相关", "还有什么", "还有没有", "推荐类似", "像", "差不多");
    private static final List<String> RAG_HINTS =
            List.of("是什么", "讲了什么", "讲什么", "介绍", "简介", "内容", "为什么", "怎么", "如何", "区别", "?", "？");
    private static final List<String> SEARCH_HINTS =
            List.of("找", "搜", "有没有", "有么", "推荐", "想看", "想读", "查");

    public AgentResponse handle(AgentRequest req) {
        String msg = req.getMessage() == null ? "" : req.getMessage().trim();
        boolean hasImage = req.getImageBase64() != null && !req.getImageBase64().isBlank();

        if (hasImage) {
            return handleVision(req, msg);
        }
        if (msg.isEmpty()) {
            return AgentResponse.builder()
                    .intent("CHAT")
                    .answer("你好，我是图书馆智能助手。可以帮你找书、回答馆藏相关问题、按关系推荐相似图书，也可以上传封面图让我识别。试试问我「推荐人工智能入门的书」。")
                    .books(List.of())
                    .mock(true)
                    .build();
        }

        String intent = routeIntent(msg);
        return switch (intent) {
            case "RELATED" -> handleRelated(msg);
            case "SEARCH" -> handleSearch(msg);
            default -> handleRag(msg);
        };
    }

    // ---------------- 意图路由 ----------------

    private String routeIntent(String msg) {
        if (containsAny(msg, RELATED_HINTS)) return "RELATED";
        // 问答类优先于找书：包含疑问意图时走 RAG
        boolean ragLike = containsAny(msg, RAG_HINTS);
        boolean searchLike = containsAny(msg, SEARCH_HINTS);
        if (ragLike && !searchLike) return "RAG";
        if (searchLike) return "SEARCH";
        return ragLike ? "RAG" : "SEARCH";
    }

    private boolean containsAny(String text, List<String> hints) {
        for (String h : hints) {
            if (text.contains(h)) return true;
        }
        return false;
    }

    // ---------------- 工具：视觉识别 ----------------

    private AgentResponse handleVision(AgentRequest req, String msg) {
        try {
            byte[] bytes = decodeImage(req.getImageBase64());
            MultipartFile file = new InMemoryMultipartFile(bytes, "cover.jpg", "image/jpeg");
            Map<String, Object> result = aiServiceClient.recognizeBookCover(file);

            String title = String.valueOf(result.getOrDefault("title", ""));
            String author = String.valueOf(result.getOrDefault("author", ""));
            double confidence = result.get("confidence") instanceof Number n ? n.doubleValue() : 0.0;

            Book matched = findBestMatch(title);
            List<AgentResponse.BookHit> hits = new ArrayList<>();
            String answer;
            if (matched != null) {
                hits.add(toHit(matched, confidence, "封面识别匹配"));
                answer = String.format("识别到《%s》%s（置信度 %.0f%%），在馆藏中找到了《%s》。需要的话我可以帮你查它的相关推荐或借阅信息。",
                        title, author.isBlank() ? "" : "（" + author + "）", confidence * 100, matched.getTitle());
            } else {
                answer = String.format("识别到《%s》%s，但馆藏里没有完全匹配的图书。可以换个角度描述需求，我帮你按内容找。",
                        title, author.isBlank() ? "" : "（" + author + "）");
            }

            GraphData graph = matched != null
                    ? graphService.subgraphForBooks(List.of(matched.getId()))
                    : null;

            return AgentResponse.builder()
                    .intent("VISION")
                    .answer(answer)
                    .books(hits)
                    .graph(graph)
                    .mock(false)
                    .build();
        } catch (Exception e) {
            log.error("Agent 视觉识别失败", e);
            return AgentResponse.builder()
                    .intent("VISION")
                    .answer("图片识别失败了：" + e.getMessage() + "。可以换一张更清晰的封面再试。")
                    .books(List.of())
                    .mock(true)
                    .build();
        }
    }

    private byte[] decodeImage(String data) {
        String b64 = data;
        int comma = b64.indexOf(',');
        if (b64.startsWith("data:") && comma > 0) {
            b64 = b64.substring(comma + 1);
        }
        return Base64.getDecoder().decode(b64);
    }

    // ---------------- 工具：语义检索找书 ----------------

    private AgentResponse handleSearch(String msg) {
        List<SearchResult> results = searchService.semanticSearch(msg, 6);
        Map<String, Book> byTitle = bookRepository.findAll().stream()
                .collect(Collectors.toMap(Book::getTitle, b -> b, (a, b) -> a));

        List<AgentResponse.BookHit> hits = results.stream().map(r -> {
            Book b = byTitle.get(r.getTitle());
            return AgentResponse.BookHit.builder()
                    .id(b == null ? null : b.getId())
                    .title(r.getTitle())
                    .author(r.getAuthor())
                    .category(r.getCategory())
                    .summary(r.getSummary())
                    .score(r.getScore())
                    .reason("语义匹配")
                    .build();
        }).collect(Collectors.toList());

        // 兜底：语义检索召回为空时，按原始词在标题/分类/作者/简介里直接匹配，
        // 避免受限于关键词同义词词典的覆盖范围。
        if (hits.isEmpty()) {
            hits = keywordFallback(msg);
        }

        String answer;
        if (hits.isEmpty()) {
            answer = "没找到合适的书，换个关键词或描述具体点试试，比如「人工智能入门」「江南文化的小说」。";
        } else {
            answer = "为你找到 " + hits.size() + " 本相关图书，按相关度排序：" +
                    hits.stream().limit(3).map(h -> "《" + h.getTitle() + "》").collect(Collectors.joining("、")) + " 等。";
        }

        List<Long> ids = hits.stream().map(AgentResponse.BookHit::getId).filter(Objects::nonNull).collect(Collectors.toList());
        return AgentResponse.builder()
                .intent("SEARCH")
                .answer(answer)
                .books(hits)
                .graph(ids.isEmpty() ? null : graphService.subgraphForBooks(ids))
                .mock(true)
                .build();
    }

    /** 关键词兜底匹配：把消息按 2~ 字滑窗 + 整词在图书各字段里找命中并打分 */
    private List<AgentResponse.BookHit> keywordFallback(String msg) {
        String q = msg.toLowerCase();
        // 抽取候选关键词：去掉常见指令词，保留有信息量的片段
        List<String> stop = List.of("推荐", "我想", "想看", "想读", "有没有", "有么", "找", "搜", "查", "一本", "的书", "的", "书", "请", "帮我", "关于");
        String cleaned = q;
        for (String s : stop) cleaned = cleaned.replace(s, " ");
        List<String> tokens = Arrays.stream(cleaned.split("[\\s，,。.、?？!！]+"))
                .filter(t -> t.length() >= 2)
                .collect(Collectors.toList());
        if (tokens.isEmpty()) tokens = List.of(q);

        // CJK 长词难以直接命中较短字段，补充 2~3 字滑窗，提升召回
        LinkedHashSet<String> grams = new LinkedHashSet<>(tokens);
        for (String t : tokens) {
            for (int n = 2; n <= 3; n++) {
                for (int i = 0; i + n <= t.length(); i++) {
                    grams.add(t.substring(i, i + n));
                }
            }
        }
        List<String> finalTokens = new ArrayList<>(grams);

        List<AbstractMap.SimpleEntry<Book, Double>> scored = new ArrayList<>();
        for (Book b : bookRepository.findAll()) {
            String title = nz(b.getTitle()).toLowerCase();
            String cat = nz(b.getCategory()).toLowerCase();
            String author = nz(b.getAuthor()).toLowerCase();
            String summary = nz(b.getSummary()).toLowerCase();
            double score = 0;
            for (String t : finalTokens) {
                if (title.contains(t)) score += 0.5;
                if (cat.contains(t)) score += 0.3;
                if (author.contains(t)) score += 0.3;
                if (summary.contains(t)) score += 0.2;
            }
            if (score > 0) scored.add(new AbstractMap.SimpleEntry<>(b, score));
        }
        return scored.stream()
                .sorted((a, c) -> Double.compare(c.getValue(), a.getValue()))
                .limit(6)
                .map(en -> {
                    Book b = en.getKey();
                    return AgentResponse.BookHit.builder()
                            .id(b.getId())
                            .title(b.getTitle())
                            .author(b.getAuthor())
                            .category(b.getCategory())
                            .summary(b.getSummary())
                            .score(Math.min(1.0, en.getValue()))
                            .reason("关键词匹配")
                            .build();
                })
                .collect(Collectors.toList());
    }

    private String nz(String s) { return s == null ? "" : s; }

    // ---------------- 工具：知识图谱关系推荐 ----------------

    private AgentResponse handleRelated(String msg) {
        // 从消息里定位一本"锚点书"：标题被《》包裹，或标题子串出现在消息中
        Book anchor = locateAnchorBook(msg);
        if (anchor == null) {
            // 找不到锚点，退化成普通检索
            AgentResponse sr = handleSearch(msg);
            sr.setAnswer("没定位到你说的是哪本书，先按关键词找了几本相关的。可以告诉我具体书名，我再沿知识图谱给你找相似的。");
            return sr;
        }

        LinkedHashMap<Long, String> related = graphService.relatedBooks(anchor.getId(), 6);
        Map<Long, Book> byId = bookRepository.findAllById(related.keySet()).stream()
                .collect(Collectors.toMap(Book::getId, b -> b));

        List<AgentResponse.BookHit> hits = related.entrySet().stream()
                .map(en -> {
                    Book b = byId.get(en.getKey());
                    if (b == null) return null;
                    return toHit(b, null, en.getValue());
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        String answer;
        if (hits.isEmpty()) {
            answer = "《" + anchor.getTitle() + "》暂时没有通过知识图谱关联到其它馆藏图书。";
        } else {
            answer = "和《" + anchor.getTitle() + "》通过知识图谱关联的有：" +
                    hits.stream().limit(4)
                            .map(h -> "《" + h.getTitle() + "》(" + h.getReason() + ")")
                            .collect(Collectors.joining("、")) + "。";
        }

        List<Long> ids = new ArrayList<>(related.keySet());
        ids.add(anchor.getId());
        return AgentResponse.builder()
                .intent("RELATED")
                .answer(answer)
                .books(hits)
                .graph(graphService.subgraphForBooks(ids))
                .mock(true)
                .build();
    }

    private Book locateAnchorBook(String msg) {
        List<Book> books = bookRepository.findAll();
        // 1. 《...》中的书名
        int l = msg.indexOf('《');
        int r = msg.indexOf('》');
        if (l >= 0 && r > l) {
            String name = msg.substring(l + 1, r);
            for (Book b : books) {
                if (b.getTitle() != null && (b.getTitle().contains(name) || name.contains(b.getTitle()))) {
                    return b;
                }
            }
        }
        // 2. 标题作为子串出现
        Book best = null;
        int bestLen = 0;
        for (Book b : books) {
            if (b.getTitle() != null && b.getTitle().length() > bestLen && msg.contains(b.getTitle())) {
                best = b;
                bestLen = b.getTitle().length();
            }
        }
        return best;
    }

    // ---------------- 工具：图谱增强 RAG 问答 ----------------

    private AgentResponse handleRag(String msg) {
        RagService.RagResult result = ragService.askWithGraph(msg, 5);
        RagResponse resp = result.response();

        List<AgentResponse.BookHit> hits = new ArrayList<>();
        Map<Long, Book> byId = bookRepository.findAllById(result.contextIds()).stream()
                .collect(Collectors.toMap(Book::getId, b -> b));
        for (Long id : result.contextIds()) {
            Book b = byId.get(id);
            if (b == null) continue;
            String reason = result.expansion().getOrDefault(id, "检索命中");
            hits.add(toHit(b, null, reason));
        }

        return AgentResponse.builder()
                .intent("RAG")
                .answer(resp.getAnswer())
                .books(hits)
                .graph(result.graph())
                .mock(Boolean.TRUE.equals(resp.getMock()))
                .build();
    }

    // ---------------- 公共辅助 ----------------

    private AgentResponse.BookHit toHit(Book b, Double score, String reason) {
        return AgentResponse.BookHit.builder()
                .id(b.getId())
                .title(b.getTitle())
                .author(b.getAuthor())
                .category(b.getCategory())
                .summary(b.getSummary())
                .score(score)
                .reason(reason)
                .build();
    }

    private Book findBestMatch(String title) {
        if (title == null || title.isBlank()) return null;
        Book best = null;
        double bestSim = 0.6;
        for (Book b : bookRepository.findAll()) {
            double sim = similarity(title, b.getTitle());
            if (sim > bestSim) {
                bestSim = sim;
                best = b;
            }
        }
        return best;
    }

    private double similarity(String s1, String s2) {
        if (s1 == null || s2 == null) return 0;
        s1 = s1.toLowerCase();
        s2 = s2.toLowerCase();
        if (s1.contains(s2) || s2.contains(s1)) return 0.9;
        int matches = 0;
        int min = Math.min(s1.length(), s2.length());
        for (int i = 0; i < min; i++) {
            if (s1.charAt(i) == s2.charAt(i)) matches++;
        }
        return (double) matches / Math.max(s1.length(), s2.length());
    }
}
