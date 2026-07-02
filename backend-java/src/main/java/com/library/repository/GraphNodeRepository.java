package com.library.repository;

import com.library.model.GraphNode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 知识图谱节点数据访问层
 */
@Repository
public interface GraphNodeRepository extends JpaRepository<GraphNode, Long> {

    Optional<GraphNode> findByNodeTypeAndNodeKey(String nodeType, String nodeKey);

    List<GraphNode> findByNodeType(String nodeType);

    List<GraphNode> findByRefBookId(Long refBookId);
}
