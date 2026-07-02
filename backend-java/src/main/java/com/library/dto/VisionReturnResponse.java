package com.library.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 视觉识别归还响应DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VisionReturnResponse {
    private boolean success;
    private String bookTitle;
    private String message;
    private String title;          // 识别的标题
    private String author;         // 识别的作者
    private String confidence;     // 置信度
    private String matchedTitle;   // 匹配到的图书标题
}
