package com.library.dto;

import lombok.Data;

/**
 * RAG 检索增强问答请求 DTO
 */
@Data
public class RagRequest {
    private String question;
    private Integer limit = 5;
}
