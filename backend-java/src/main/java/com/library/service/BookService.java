package com.library.service;

import com.library.dto.BookDTO;
import com.library.model.Book;
import com.library.repository.BookRepository;
import com.library.repository.BorrowRecordRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 图书服务
 */
@Service
@RequiredArgsConstructor
public class BookService {

    private final BookRepository bookRepository;
    private final BorrowRecordRepository borrowRecordRepository;
    private final CacheService cacheService;

    /**
     * 获取所有图书
     */
    public List<BookDTO> getAllBooks() {
        return bookRepository.findAll().stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    /**
     * 根据ID获取图书
     */
    public BookDTO getBookById(Long id) {
        Book book = bookRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Book not found"));
        return convertToDTO(book);
    }

    /**
     * 获取热门图书 Top 10（使用Redis缓存）
     */
    public List<BookDTO> getTopBooks() {
        // 尝试从缓存获取
        try {
            List<BookDTO> cached = cacheService.getJson("books:top10", new TypeReference<List<BookDTO>>() {});
            if (cached != null) {
                return cached;
            }
        } catch (Exception e) {
            // 缓存读取失败，继续从数据库查询
        }

        // 从数据库查询
        List<BookDTO> books = bookRepository.findTop10ByOrderByBorrowCountDesc().stream()
                .limit(10)
                .map(this::convertToDTO)
                .collect(Collectors.toList());

        // 缓存2小时
        try {
            cacheService.setJson("books:top10", books, 7200);
        } catch (Exception e) {
            // 缓存写入失败，不影响业务
        }

        return books;
    }

    /**
     * 创建图书
     */
    @Transactional
    public BookDTO createBook(BookDTO bookDTO) {
        Book book = new Book();
        book.setIsbn(bookDTO.getIsbn());
        book.setTitle(bookDTO.getTitle());
        book.setAuthor(bookDTO.getAuthor());
        book.setCategory(bookDTO.getCategory());
        book.setSummary(bookDTO.getSummary());
        book.setCoverUrl(bookDTO.getCoverUrl());
        book.setTotalCopies(bookDTO.getTotalCopies() != null ? bookDTO.getTotalCopies() : 1);
        book.setAvailableCopies(bookDTO.getAvailableCopies() != null ? bookDTO.getAvailableCopies() : 1);
        book.setBorrowCount(0);

        book = bookRepository.save(book);

        // 清除缓存
        cacheService.delete("books:top10");

        return convertToDTO(book);
    }

    /**
     * 更新图书
     */
    @Transactional
    public BookDTO updateBook(Long id, BookDTO bookDTO) {
        Book book = bookRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Book not found"));

        if (bookDTO.getTitle() != null) book.setTitle(bookDTO.getTitle());
        if (bookDTO.getAuthor() != null) book.setAuthor(bookDTO.getAuthor());
        if (bookDTO.getCategory() != null) book.setCategory(bookDTO.getCategory());
        if (bookDTO.getSummary() != null) book.setSummary(bookDTO.getSummary());
        if (bookDTO.getCoverUrl() != null) book.setCoverUrl(bookDTO.getCoverUrl());
        if (bookDTO.getTotalCopies() != null) book.setTotalCopies(bookDTO.getTotalCopies());
        if (bookDTO.getAvailableCopies() != null) book.setAvailableCopies(bookDTO.getAvailableCopies());

        book = bookRepository.save(book);

        // 清除缓存
        cacheService.delete("books:top10");

        return convertToDTO(book);
    }

    /**
     * 删除图书（管理端）
     * 若仍有未归还的借阅记录则拒绝删除
     */
    @Transactional
    public void deleteBook(Long id) {
        Book book = bookRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Book not found"));

        boolean hasActive = !borrowRecordRepository
                .findByBookId(id).stream()
                .allMatch(r -> r.getReturnedAt() != null);
        if (hasActive) {
            throw new IllegalStateException("Book has active borrow records");
        }

        bookRepository.delete(book);

        // 清除缓存
        cacheService.delete("books:top10");
    }

    /**
     * 转换为DTO
     */
    private BookDTO convertToDTO(Book book) {
        BookDTO dto = new BookDTO();
        dto.setId(book.getId());
        dto.setIsbn(book.getIsbn());
        dto.setTitle(book.getTitle());
        dto.setAuthor(book.getAuthor());
        dto.setCategory(book.getCategory());
        dto.setSummary(book.getSummary());
        dto.setCoverUrl(book.getCoverUrl());
        dto.setTotalCopies(book.getTotalCopies());
        dto.setAvailableCopies(book.getAvailableCopies());
        dto.setBorrowCount(book.getBorrowCount());
        dto.setCreatedAt(book.getCreatedAt());
        dto.setUpdatedAt(book.getUpdatedAt());
        return dto;
    }
}
