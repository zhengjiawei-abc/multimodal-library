package com.library.service;

import com.library.dto.VisionReturnResponse;
import com.library.model.Book;
import com.library.model.BorrowRecord;
import com.library.repository.BookRepository;
import com.library.repository.BorrowRecordRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 视觉识别服务
 * 集成AI微服务进行图书封面识别
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VisionService {

    private final BookRepository bookRepository;
    private final BorrowRecordRepository borrowRecordRepository;
    private final AIServiceClient aiServiceClient;

    /**
     * 识别并归还图书
     */
    public VisionReturnResponse recognizeAndReturn(Long userId, MultipartFile image) {
        try {
            // 1. 调用AI服务识别封面
            Map<String, Object> recognitionResult = aiServiceClient.recognizeBookCover(image);

            String title = (String) recognitionResult.get("title");
            String author = (String) recognitionResult.get("author");
            Double confidence = ((Number) recognitionResult.getOrDefault("confidence", 0.0)).doubleValue();

            log.info("识别结果: title={}, author={}, confidence={}", title, author, confidence);

            // 2. 在数据库中匹配图书
            List<Book> allBooks = bookRepository.findAll();
            Book matchedBook = findBestMatch(title, allBooks);

            if (matchedBook == null) {
                return VisionReturnResponse.builder()
                        .success(false)
                        .title(title)
                        .author(author)
                        .confidence(String.valueOf(confidence))
                        .message("未在馆藏中找到匹配的图书")
                        .build();
            }

            // 3. 查找借阅记录
            List<BorrowRecord> activeRecords = borrowRecordRepository
                    .findByUserIdAndBookIdAndReturnedAtIsNull(userId, matchedBook.getId());

            if (activeRecords.isEmpty()) {
                return VisionReturnResponse.builder()
                        .success(false)
                        .title(title)
                        .author(author)
                        .confidence(String.valueOf(confidence))
                        .matchedTitle(matchedBook.getTitle())
                        .message("该用户未借阅此书")
                        .build();
            }

            // 4. 执行归还
            BorrowRecord record = activeRecords.get(0);
            record.setReturnedAt(LocalDateTime.now());
            borrowRecordRepository.save(record);

            // 5. 更新图书库存
            matchedBook.setAvailableCopies(matchedBook.getAvailableCopies() + 1);
            bookRepository.save(matchedBook);

            return VisionReturnResponse.builder()
                    .success(true)
                    .title(title)
                    .author(author)
                    .confidence(String.valueOf(confidence))
                    .matchedTitle(matchedBook.getTitle())
                    .bookTitle(matchedBook.getTitle())
                    .message("归还成功！")
                    .build();

        } catch (Exception e) {
            log.error("视觉识别归还失败", e);
            return VisionReturnResponse.builder()
                    .success(false)
                    .message("识别失败: " + e.getMessage())
                    .build();
        }
    }

    /**
     * 模糊匹配图书
     */
    private Book findBestMatch(String recognizedTitle, List<Book> books) {
        if (recognizedTitle == null || recognizedTitle.isEmpty()) {
            return null;
        }

        double maxSimilarity = 0.0;
        Book bestMatch = null;

        for (Book book : books) {
            double similarity = calculateSimilarity(recognizedTitle, book.getTitle());
            if (similarity > maxSimilarity && similarity > 0.6) {
                maxSimilarity = similarity;
                bestMatch = book;
            }
        }

        return bestMatch;
    }

    /**
     * 计算字符串相似度
     */
    private double calculateSimilarity(String s1, String s2) {
        if (s1 == null || s2 == null) {
            return 0.0;
        }

        s1 = s1.toLowerCase();
        s2 = s2.toLowerCase();

        // 简单的字符匹配相似度
        int matches = 0;
        int minLen = Math.min(s1.length(), s2.length());

        for (int i = 0; i < minLen; i++) {
            if (s1.charAt(i) == s2.charAt(i)) {
                matches++;
            }
        }

        return (double) matches / Math.max(s1.length(), s2.length());
    }
}
