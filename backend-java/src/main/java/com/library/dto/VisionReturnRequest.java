package com.library.dto;

import lombok.Data;

/**
 * 视觉识别归还请求DTO
 */
@Data
public class VisionReturnRequest {
    private Long userId;
    private String imageBase64; // Base64编码的图片
}
