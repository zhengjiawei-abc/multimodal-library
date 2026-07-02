package com.library.repository;

import com.library.model.GraphEdge;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 知识图谱边数据访问层
 */
@Repository
public interface GraphEdgeRepository extends JpaRepository<GraphEdge, Long> {

    /** 查询与某个节点直接相连的所有边（双向） */
    @Query("SELECT e FROM GraphEdge e WHERE e.sourceId = :nodeId OR e.targetId = :nodeId")
    List<GraphEdge> findConnected(@Param("nodeId") Long nodeId);
}
