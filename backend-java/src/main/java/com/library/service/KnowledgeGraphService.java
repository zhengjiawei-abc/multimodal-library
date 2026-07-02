package com.library.service;

import com.library.dto.GraphData;
import com.library.model.Book;
import com.library.model.BorrowRecord;
import com.library.model.GraphEdge;
import com.library.model.GraphNode;
import com.library.repository.BookRepository;
import com.library.repository.BorrowRecordRepository;
import com.library.repository.GraphEdgeRepository;
import com.library.repository.GraphNodeRepository;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 关系型知识图谱服务
 *
 * 节点类型：BOOK（图书）、AUTHOR（作者）、CATEGORY（分类）、TOPIC（主题关键词）
 * 关系类型：
 *   WROTE        作者 -> 图书
 *   BELONGS_TO   图书 -> 分类
 *   ABOUT        图书 -> 主题
 *   SIMILAR_TO   图书 <-> 图书（同分类/同作者/同主题，权重叠加）
 *   CO_BORROWED  图书 <-> 图书（被同一用户借过）
 *
 * 图谱在应用启动时从业务数据自动构建并落地到 graph_nodes / graph_edges 两张关系表。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class KnowledgeGraphService {

    private final BookRepository bookRepository;
    private final BorrowRecordRepository borrowRecordRepository;
    private final GraphNodeRepository nodeRepository;
    private final GraphEdgeRepository edgeRepository;

    public static final String T_BOOK = "BOOK";
    public static final String T_AUTHOR = "AUTHOR";
    public static final String T_CATEGORY = "CATEGORY";
    public static final String T_TOPIC = "TOPIC";

    // 主题关键词词典：从书名/简介里抽取，构成 TOPIC 节点
    private static final Map<String, List<String>> TOPIC_KEYWORDS = Map.of(
            "人工智能", List.of("人工智能", "AI", "机器学习", "深度学习", "神经网络"),
            "编程", List.of("编程", "Python", "Java", "算法", "数据结构", "代码"),
            "江南文化", List.of("江南", "苏州", "园林", "水乡"),
            "古典文学", List.of("红楼梦", "古典", "名著", "诗词")
    );

    /** 应用启动时构建图谱（仅当为空时，避免重复堆积） */
    @PostConstruct
    @Transactional
    public void initGraphIfEmpty() {
        try {
            if (nodeRepository.count() == 0) {
                rebuild();
            }
        } catch (Exception e) {
            log.warn("知识图谱初始化跳过（表可能尚未就绪）: {}", e.getMessage());
        }
    }

    /** 全量重建图谱 */
    @Transactional
    public synchronized void rebuild() {
        edgeRepository.deleteAllInBatch();
        nodeRepository.deleteAllInBatch();

        List<Book> books = bookRepository.findAll();
        Map<String, GraphNode> nodeCache = new HashMap<>();

        // 1. 节点：图书 / 作者 / 分类 / 主题
        for (Book b : books) {
            GraphNode bookNode = upsertNode(nodeCache, T_BOOK, String.valueOf(b.getId()), b.getTitle(),
                    b.getId(), Math.max(1, b.getBorrowCount() == null ? 1 : b.getBorrowCount()));

            if (notBlank(b.getAuthor())) {
                GraphNode authorNode = upsertNode(nodeCache, T_AUTHOR, b.getAuthor(), b.getAuthor(), null, 1);
                addEdge(authorNode, bookNode, "WROTE", 1.0);
                bumpWeight(authorNode);
            }
            if (notBlank(b.getCategory())) {
                GraphNode catNode = upsertNode(nodeCache, T_CATEGORY, b.getCategory(), b.getCategory(), null, 1);
                addEdge(bookNode, catNode, "BELONGS_TO", 1.0);
                bumpWeight(catNode);
            }
            for (String topic : extractTopics(b)) {
                GraphNode topicNode = upsertNode(nodeCache, T_TOPIC, topic, topic, null, 1);
                addEdge(bookNode, topicNode, "ABOUT", 1.0);
                bumpWeight(topicNode);
            }
        }

        // 持久化节点（拿到 id）
        nodeRepository.saveAll(nodeCache.values());

        // 基础边（WROTE / BELONGS_TO / ABOUT）：节点已有 id，解析引用
        resolvePendingEdges();
        List<GraphEdge> edges = new ArrayList<>(pendingEdges);
        pendingEdges.clear();

        // 2. 派生关系：SIMILAR_TO（同作者/同分类/同主题）
        edges.addAll(buildSimilarEdges(books, nodeCache));

        // 3. 行为关系：CO_BORROWED（被同一用户借过的书）
        edges.addAll(buildCoBorrowEdges(nodeCache));

        edgeRepository.saveAll(edges);
        log.info("知识图谱重建完成：{} 节点 / {} 边", nodeCache.size(), edges.size());
    }

    // ---- 构建辅助：节点/边缓存 ----

    private final List<GraphEdge> pendingEdges = new ArrayList<>();

    private GraphNode upsertNode(Map<String, GraphNode> cache, String type, String key,
                                 String label, Long bookId, int weight) {
        String ck = type + "::" + key;
        GraphNode node = cache.get(ck);
        if (node == null) {
            node = new GraphNode();
            node.setNodeType(type);
            node.setNodeKey(key);
            node.setLabel(label);
            node.setRefBookId(bookId);
            node.setWeight(weight);
            cache.put(ck, node);
        }
        return node;
    }

    private void bumpWeight(GraphNode node) {
        node.setWeight(node.getWeight() + 1);
    }

    private void addEdge(GraphNode source, GraphNode target, String relation, double weight) {
        // 节点此时可能还没 id，用占位边，持久化前再解析；这里直接缓存对象引用
        GraphEdge e = new GraphEdge();
        e.setRelation(relation);
        e.setWeight(weight);
        // 用 transient 引用挂在 map 上：通过 source/target 对象在 saveAll 后取 id
        pendingEdgeRefs.add(new EdgeRef(source, target, e));
    }

    private record EdgeRef(GraphNode source, GraphNode target, GraphEdge edge) {}
    private final List<EdgeRef> pendingEdgeRefs = new ArrayList<>();

    // saveAll 之后把对象引用解析成 id
    private void resolvePendingEdges() {
        for (EdgeRef ref : pendingEdgeRefs) {
            ref.edge().setSourceId(ref.source().getId());
            ref.edge().setTargetId(ref.target().getId());
            pendingEdges.add(ref.edge());
        }
        pendingEdgeRefs.clear();
    }

    private List<GraphEdge> buildSimilarEdges(List<Book> books, Map<String, GraphNode> cache) {
        List<GraphEdge> result = new ArrayList<>();
        for (int i = 0; i < books.size(); i++) {
            for (int j = i + 1; j < books.size(); j++) {
                Book a = books.get(i);
                Book b = books.get(j);
                double w = 0;
                if (Objects.equals(a.getAuthor(), b.getAuthor()) && notBlank(a.getAuthor())) w += 2.0;
                if (Objects.equals(a.getCategory(), b.getCategory()) && notBlank(a.getCategory())) w += 1.0;
                Set<String> ta = new HashSet<>(extractTopics(a));
                ta.retainAll(new HashSet<>(extractTopics(b)));
                w += ta.size() * 1.0;
                if (w > 0) {
                    GraphNode na = cache.get(T_BOOK + "::" + a.getId());
                    GraphNode nb = cache.get(T_BOOK + "::" + b.getId());
                    GraphEdge e = new GraphEdge();
                    e.setSourceId(na.getId());
                    e.setTargetId(nb.getId());
                    e.setRelation("SIMILAR_TO");
                    e.setWeight(w);
                    result.add(e);
                }
            }
        }
        return result;
    }

    private List<GraphEdge> buildCoBorrowEdges(Map<String, GraphNode> cache) {
        List<BorrowRecord> records = borrowRecordRepository.findAll();
        Map<Long, Set<Long>> userBooks = new HashMap<>();
        for (BorrowRecord r : records) {
            userBooks.computeIfAbsent(r.getUserId(), k -> new HashSet<>()).add(r.getBookId());
        }
        Map<String, Double> pairWeight = new HashMap<>();
        for (Set<Long> bookSet : userBooks.values()) {
            List<Long> list = new ArrayList<>(bookSet);
            for (int i = 0; i < list.size(); i++) {
                for (int j = i + 1; j < list.size(); j++) {
                    long lo = Math.min(list.get(i), list.get(j));
                    long hi = Math.max(list.get(i), list.get(j));
                    pairWeight.merge(lo + "_" + hi, 1.0, Double::sum);
                }
            }
        }
        List<GraphEdge> result = new ArrayList<>();
        for (Map.Entry<String, Double> en : pairWeight.entrySet()) {
            String[] parts = en.getKey().split("_");
            GraphNode na = cache.get(T_BOOK + "::" + parts[0]);
            GraphNode nb = cache.get(T_BOOK + "::" + parts[1]);
            if (na == null || nb == null) continue;
            GraphEdge e = new GraphEdge();
            e.setSourceId(na.getId());
            e.setTargetId(nb.getId());
            e.setRelation("CO_BORROWED");
            e.setWeight(en.getValue());
            result.add(e);
        }
        return result;
    }

    private List<String> extractTopics(Book book) {
        String text = ((book.getTitle() == null ? "" : book.getTitle()) + " " +
                (book.getSummary() == null ? "" : book.getSummary())).toLowerCase();
        List<String> topics = new ArrayList<>();
        for (Map.Entry<String, List<String>> en : TOPIC_KEYWORDS.entrySet()) {
            for (String kw : en.getValue()) {
                if (text.contains(kw.toLowerCase())) {
                    topics.add(en.getKey());
                    break;
                }
            }
        }
        return topics;
    }

    private boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }

    // ==================== 查询 / 可视化 ====================

    /** 整张图谱（ECharts 格式），用于知识图谱可视化页 */
    @Transactional(readOnly = true)
    public GraphData fullGraph() {
        List<GraphNode> nodes = nodeRepository.findAll();
        List<GraphEdge> edges = edgeRepository.findAll();
        return toGraphData(nodes, edges);
    }

    /**
     * 以一组图书为种子，取 1 跳邻居子图（用于 Agent 回答里的关系展示）
     */
    @Transactional(readOnly = true)
    public GraphData subgraphForBooks(Collection<Long> bookIds) {
        if (bookIds == null || bookIds.isEmpty()) {
            return GraphData.builder().nodes(List.of()).links(List.of()).categories(categoryList()).build();
        }
        Set<Long> nodeIds = new HashSet<>();
        Set<GraphEdge> keptEdges = new HashSet<>();
        for (Long bookId : bookIds) {
            for (GraphNode seed : nodeRepository.findByRefBookId(bookId)) {
                nodeIds.add(seed.getId());
                for (GraphEdge e : edgeRepository.findConnected(seed.getId())) {
                    keptEdges.add(e);
                    nodeIds.add(e.getSourceId());
                    nodeIds.add(e.getTargetId());
                }
            }
        }
        List<GraphNode> nodes = nodeRepository.findAllById(nodeIds);
        return toGraphData(nodes, new ArrayList<>(keptEdges));
    }

    /**
     * 基于图谱的关系推荐：给定一本书，沿 SIMILAR_TO / CO_BORROWED / 同作者 找相关书
     * 返回 [bookId -> 推荐理由]，按关系强度排序
     */
    @Transactional(readOnly = true)
    public LinkedHashMap<Long, String> relatedBooks(Long bookId, int limit) {
        LinkedHashMap<Long, String> result = new LinkedHashMap<>();
        List<GraphNode> seeds = nodeRepository.findByRefBookId(bookId);
        if (seeds.isEmpty()) return result;
        GraphNode bookNode = seeds.stream()
                .filter(n -> T_BOOK.equals(n.getNodeType())).findFirst().orElse(null);
        if (bookNode == null) return result;

        Map<Long, Double> score = new HashMap<>();
        Map<Long, String> reason = new HashMap<>();

        // 直接的书-书关系
        for (GraphEdge e : edgeRepository.findConnected(bookNode.getId())) {
            Long otherNodeId = e.getSourceId().equals(bookNode.getId()) ? e.getTargetId() : e.getSourceId();
            GraphNode other = nodeRepository.findById(otherNodeId).orElse(null);
            if (other == null) continue;

            if (T_BOOK.equals(other.getNodeType()) && other.getRefBookId() != null) {
                score.merge(other.getRefBookId(), e.getWeight(), Double::sum);
                reason.putIfAbsent(other.getRefBookId(),
                        "CO_BORROWED".equals(e.getRelation()) ? "借过这本书的人也借了它" : "题材/作者相近");
            } else if (T_AUTHOR.equals(other.getNodeType()) || T_CATEGORY.equals(other.getNodeType())
                    || T_TOPIC.equals(other.getNodeType())) {
                // 2 跳：作者/分类/主题 -> 其它书
                String via = other.getLabel();
                for (GraphEdge e2 : edgeRepository.findConnected(other.getId())) {
                    Long farId = e2.getSourceId().equals(other.getId()) ? e2.getTargetId() : e2.getSourceId();
                    GraphNode far = nodeRepository.findById(farId).orElse(null);
                    if (far == null || !T_BOOK.equals(far.getNodeType()) || far.getRefBookId() == null) continue;
                    if (far.getRefBookId().equals(bookId)) continue;
                    score.merge(far.getRefBookId(), 0.5, Double::sum);
                    reason.putIfAbsent(far.getRefBookId(), buildVia(other.getNodeType(), via));
                }
            }
        }

        score.entrySet().stream()
                .sorted(Map.Entry.<Long, Double>comparingByValue().reversed())
                .limit(limit)
                .forEach(en -> result.put(en.getKey(), reason.get(en.getKey())));
        return result;
    }

    private String buildVia(String type, String label) {
        return switch (type) {
            case T_AUTHOR -> "同作者：" + label;
            case T_CATEGORY -> "同分类：" + label;
            case T_TOPIC -> "同主题：" + label;
            default -> "相关：" + label;
        };
    }

    // ==================== 转 ECharts 格式 ====================

    private static final List<String> CATEGORY_ORDER = List.of(T_BOOK, T_AUTHOR, T_CATEGORY, T_TOPIC);
    private static final Map<String, String> CATEGORY_LABEL = Map.of(
            T_BOOK, "图书", T_AUTHOR, "作者", T_CATEGORY, "分类", T_TOPIC, "主题");

    private List<String> categoryList() {
        return CATEGORY_ORDER.stream().map(CATEGORY_LABEL::get).collect(Collectors.toList());
    }

    private GraphData toGraphData(List<GraphNode> nodes, List<GraphEdge> edges) {
        Set<Long> present = nodes.stream().map(GraphNode::getId).collect(Collectors.toSet());
        List<GraphData.Node> outNodes = nodes.stream().map(n -> GraphData.Node.builder()
                .id(String.valueOf(n.getId()))
                .name(n.getLabel())
                .type(n.getNodeType())
                .category(Math.max(0, CATEGORY_ORDER.indexOf(n.getNodeType())))
                .symbolSize(symbolSize(n))
                .bookId(n.getRefBookId())
                .build()).collect(Collectors.toList());

        List<GraphData.Link> outLinks = edges.stream()
                .filter(e -> present.contains(e.getSourceId()) && present.contains(e.getTargetId()))
                .map(e -> GraphData.Link.builder()
                        .source(String.valueOf(e.getSourceId()))
                        .target(String.valueOf(e.getTargetId()))
                        .relation(e.getRelation())
                        .value(e.getWeight())
                        .build())
                .collect(Collectors.toList());

        return GraphData.builder()
                .nodes(outNodes)
                .links(outLinks)
                .categories(categoryList())
                .build();
    }

    private double symbolSize(GraphNode n) {
        double base = switch (n.getNodeType()) {
            case T_BOOK -> 24;
            case T_AUTHOR -> 20;
            case T_CATEGORY -> 28;
            default -> 16;
        };
        return base + Math.min(20, n.getWeight() * 1.5);
    }
}
