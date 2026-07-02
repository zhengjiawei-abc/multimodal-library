package com.library.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * RAG 检索增强问答响应 DTO
 */
@Data
@Builder
public class RagResponse {
    private String question;
    private String answer;
    private List<SearchResult> sources;
    private Integer usedContext;
    private Boolean mock;
}
