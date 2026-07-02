package com.library.model;

import jakarta.persistence.*;
import lombok.Data;

/**
 * 知识图谱节点
 * 关系型存储：每个节点是图书 / 作者 / 分类 / 主题等实体
 */
@Data
@Entity
@Table(
    name = "graph_nodes",
    uniqueConstraints = @UniqueConstraint(columnNames = {"node_type", "node_key"}),
    indexes = {
        @Index(name = "idx_node_type", columnList = "node_type"),
        @Index(name = "idx_node_key", columnList = "node_key")
    }
)
public class GraphNode {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 节点类型：BOOK / AUTHOR / CATEGORY / TOPIC */
    @Column(name = "node_type", nullable = false, length = 32)
    private String nodeType;

    /** 节点业务键：BOOK 用书 id，其余用名称，用于去重 */
    @Column(name = "node_key", nullable = false, length = 200)
    private String nodeKey;

    /** 展示名称 */
    @Column(nullable = false, length = 300)
    private String label;

    /** 关联的图书 id（仅 BOOK 节点有值），便于前端跳详情 */
    @Column(name = "ref_book_id")
    private Long refBookId;

    /** 节点权重，用于可视化点的大小（出现/借阅次数） */
    @Column(nullable = false)
    private Integer weight = 1;
}
