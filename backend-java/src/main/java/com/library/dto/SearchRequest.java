package com.library.dto;

import lombok.Data;

/**
 * 搜索请求DTO
 */
@Data
public class SearchRequest {
    private String query;
    private String searchType = "semantic"; // semantic, keyword
    private Integer limit = 10;
}
