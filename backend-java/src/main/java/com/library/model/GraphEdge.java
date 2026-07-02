package com.library.model;

import jakarta.persistence.*;
import lombok.Data;

/**
 * 知识图谱边（关系）
 * 关系型存储：source/target 指向 graph_nodes.id
 */
@Data
@Entity
@Table(
    name = "graph_edges",
    indexes = {
        @Index(name = "idx_edge_source", columnList = "source_id"),
        @Index(name = "idx_edge_target", columnList = "target_id"),
        @Index(name = "idx_edge_relation", columnList = "relation")
    }
)
public class GraphEdge {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "source_id", nullable = false)
    private Long sourceId;

    @Column(name = "target_id", nullable = false)
    private Long targetId;

    /** 关系类型：WROTE / BELONGS_TO / SIMILAR_TO / CO_BORROWED */
    @Column(nullable = false, length = 32)
    private String relation;

    /** 关系强度，用于排序与连线粗细 */
    @Column(nullable = false)
    private Double weight = 1.0;
}
