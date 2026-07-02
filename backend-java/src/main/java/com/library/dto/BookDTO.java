package com.library.dto;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * 图书 DTO
 */
@Data
public class BookDTO {
    private Long id;
    private String isbn;
    private String title;
    private String author;
    private String category;
    private String summary;
    private String coverUrl;
    private Integer totalCopies;
    private Integer availableCopies;
    private Integer borrowCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
