package com.library.dto;

import lombok.Builder;
import lombok.Data;

/**
 * 搜索结果 DTO
 */
@Data
@Builder
public class SearchResult {
    private String title;
    private String author;
    private String category;
    private String summary;
    private Double score;
}
