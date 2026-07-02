package com.library.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 前端可视化用的图谱数据（ECharts 力导向图格式）
 */
@Data
@Builder
public class GraphData {
    private List<Node> nodes;
    private List<Link> links;
    private List<String> categories;

    @Data
    @Builder
    public static class Node {
        private String id;          // 字符串 id，ECharts 需要
        private String name;        // 展示名
        private String type;        // BOOK / AUTHOR / CATEGORY / TOPIC
        private int category;       // ECharts 分类索引（用于配色/图例）
        private double symbolSize;  // 点大小
        private Long bookId;        // BOOK 节点对应的图书 id（可空）
    }

    @Data
    @Builder
    public static class Link {
        private String source;
        private String target;
        private String relation;
        private double value;
    }
}
