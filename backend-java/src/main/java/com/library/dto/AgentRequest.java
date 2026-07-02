package com.library.dto;

import lombok.Data;

/**
 * 多模态 Agent 请求
 * message 为用户文本；imageBase64 为可选的封面图（拍照找书/识别）
 */
@Data
public class AgentRequest {
    private String message;
    private String imageBase64;   // 可选：data URL 或纯 base64
    private Long userId;          // 可选：登录用户，用于个性化与归还
}
