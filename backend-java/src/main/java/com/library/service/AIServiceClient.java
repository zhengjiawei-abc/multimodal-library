package com.library.service;

import com.library.dto.VisionReturnResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/**
 * AI服务客户端
 * 调用Python AI微服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AIServiceClient {

    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${ai.service.url:http://localhost:8001}")
    private String aiServiceUrl;

    /**
     * 调用AI服务识别图书封面
     */
    public Map<String, Object> recognizeBookCover(MultipartFile image) {
        try {
            String url = aiServiceUrl + "/api/ai/vision/recognize";

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.MULTIPART_FORM_DATA);

            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("image", new ByteArrayResource(image.getBytes()) {
                @Override
                public String getFilename() {
                    return image.getOriginalFilename();
                }
            });

            HttpEntity<MultiValueMap<String, Object>> requestEntity = new HttpEntity<>(body, headers);
            ResponseEntity<Map> response = restTemplate.postForEntity(url, requestEntity, Map.class);

            return response.getBody();
        } catch (Exception e) {
            log.error("调用AI服务失败", e);
            throw new RuntimeException("AI服务调用失败: " + e.getMessage());
        }
    }

    /**
     * 调用AI服务进行NLP搜索
     */
    public Map<String, Object> nlpSearch(String query, int limit) {
        try {
            String url = aiServiceUrl + "/api/ai/search";

            Map<String, Object> request = Map.of(
                "query", query,
                "limit", limit
            );

            ResponseEntity<Map> response = restTemplate.postForEntity(url, request, Map.class);
            return response.getBody();
        } catch (Exception e) {
            log.error("调用AI搜索服务失败", e);
            throw new RuntimeException("AI搜索服务调用失败: " + e.getMessage());
        }
    }

    /**
     * 调用AI服务进行 RAG 检索增强问答
     * @param question     用户问题
     * @param contextBooks 检索阶段命中的图书（作为生成阶段的上下文）
     * @return AI 生成结果；调用失败返回 null，由调用方降级处理
     */
    public Map<String, Object> ragGenerate(String question, java.util.List<Map<String, Object>> contextBooks) {
        try {
            String url = aiServiceUrl + "/api/ai/rag";

            Map<String, Object> request = Map.of(
                "question", question,
                "context_books", contextBooks
            );

            ResponseEntity<Map> response = restTemplate.postForEntity(url, request, Map.class);
            return response.getBody();
        } catch (Exception e) {
            log.warn("调用AI RAG服务失败，将降级为本地生成: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 调用AI服务进行向量语义检索
     * @param query 查询语句
     * @param books 图书全集（每项含 id/title/author/category/summary）
     * @param limit 返回数量上限
     * @return 含 hits（id+score）与 method 的结果；调用失败返回 null 由调用方 fallback
     */
    public Map<String, Object> vectorSearch(String query, java.util.List<Map<String, Object>> books, int limit) {
        try {
            String url = aiServiceUrl + "/api/ai/vector-search";

            Map<String, Object> request = Map.of(
                "query", query,
                "books", books,
                "limit", limit
            );

            ResponseEntity<Map> response = restTemplate.postForEntity(url, request, Map.class);
            return response.getBody();
        } catch (Exception e) {
            log.warn("调用AI向量检索服务失败，将退回关键词匹配: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 检查AI服务健康状态
     */
    public boolean isHealthy() {
        try {
            String url = aiServiceUrl + "/health";
            ResponseEntity<Map> response = restTemplate.getForEntity(url, Map.class);
            return response.getStatusCode() == HttpStatus.OK;
        } catch (Exception e) {
            log.warn("AI服务不可用: {}", e.getMessage());
            return false;
        }
    }
}
