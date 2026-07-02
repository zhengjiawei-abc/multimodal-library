package com.library.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 多模态 Agent 响应
 */
@Data
@Builder
public class AgentResponse {
    /** 命中的意图/工具：SEARCH / RAG / RELATED / VISION / CHAT */
    private String intent;

    /** 给用户看的自然语言回答 */
    private String answer;

    /** 结构化命中的图书卡片（前端可点击跳详情） */
    private List<BookHit> books;

    /** 本轮用到的知识图谱子图（关系可视化），可空 */
    private GraphData graph;

    /** 是否走的 mock（无大模型 key 时的演示回答） */
    private boolean mock;

    @Data
    @Builder
    public static class BookHit {
        private Long id;
        private String title;
        private String author;
        private String category;
        private String summary;
        private Double score;
        private String reason;   // 命中/推荐原因，例如「与《X》同作者」
    }
}
