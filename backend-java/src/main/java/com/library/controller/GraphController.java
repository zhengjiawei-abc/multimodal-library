package com.library.controller;

import com.library.dto.GraphData;
import com.library.service.KnowledgeGraphService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 知识图谱控制器
 * 提供图谱可视化数据、子图查询与重建
 */
@RestController
@RequestMapping("/graph")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class GraphController {

    private final KnowledgeGraphService graphService;

    /** 整张知识图谱（ECharts 力导向图数据） */
    @GetMapping
    public GraphData fullGraph() {
        return graphService.fullGraph();
    }

    /** 某本书的关系子图 */
    @GetMapping("/book/{bookId}")
    public GraphData bookSubgraph(@PathVariable Long bookId) {
        return graphService.subgraphForBooks(List.of(bookId));
    }

    /** 某本书的关系推荐（图谱多跳） */
    @GetMapping("/book/{bookId}/related")
    public Map<Long, String> related(@PathVariable Long bookId,
                                     @RequestParam(defaultValue = "6") int limit) {
        return graphService.relatedBooks(bookId, limit);
    }

    /** 从当前业务数据重建图谱（管理用） */
    @PostMapping("/rebuild")
    public GraphData rebuild() {
        graphService.rebuild();
        return graphService.fullGraph();
    }
}
