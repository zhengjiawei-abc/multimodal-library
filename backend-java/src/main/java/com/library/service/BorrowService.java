package com.library.service;

import com.library.model.Book;
import com.library.model.BorrowRecord;
import com.library.model.User;
import com.library.repository.BookRepository;
import com.library.repository.BorrowRecordRepository;
import com.library.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 借还书服务
 */
@Service
@RequiredArgsConstructor
public class BorrowService {

    private final BorrowRecordRepository borrowRecordRepository;
    private final BookRepository bookRepository;
    private final UserRepository userRepository;
    private final CacheService cacheService;

    /**
     * 借书
     */
    @Transactional
    public BorrowRecord borrowBook(Long userId, Long bookId) {
        // 验证用户
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        // 验证图书
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new IllegalArgumentException("Book not found"));

        // 检查是否有可借副本
        if (book.getAvailableCopies() <= 0) {
            throw new IllegalArgumentException("No available copies");
        }

        // 检查用户是否已借阅该书且未归还
        List<BorrowRecord> activeRecords = borrowRecordRepository
                .findByUserIdAndBookIdAndReturnedAtIsNull(userId, bookId);
        if (!activeRecords.isEmpty()) {
            throw new IllegalArgumentException("User has already borrowed this book");
        }

        // 创建借阅记录
        BorrowRecord record = new BorrowRecord();
        record.setUserId(userId);
        record.setBookId(bookId);
        record.setBorrowedAt(LocalDateTime.now());
        record = borrowRecordRepository.save(record);

        // 更新图书信息
        book.setAvailableCopies(book.getAvailableCopies() - 1);
        book.setBorrowCount(book.getBorrowCount() + 1);
        bookRepository.save(book);

        // 清除缓存
        cacheService.delete("books:top10");

        return record;
    }

    /**
     * 还书
     */
    @Transactional
    public BorrowRecord returnBook(Long userId, Long bookId) {
        // 查找借阅记录
        List<BorrowRecord> activeRecords = borrowRecordRepository
                .findByUserIdAndBookIdAndReturnedAtIsNull(userId, bookId);

        if (activeRecords.isEmpty()) {
            throw new IllegalArgumentException("No active borrow record found");
        }

        BorrowRecord record = activeRecords.get(0);
        record.setReturnedAt(LocalDateTime.now());
        record.setStatus("returned");
        record = borrowRecordRepository.save(record);

        // 更新图书可用副本数
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new IllegalArgumentException("Book not found"));
        book.setAvailableCopies(book.getAvailableCopies() + 1);
        bookRepository.save(book);

        return record;
    }

    /**
     * 获取用户借阅记录
     */
    public List<BorrowRecord> getUserBorrowRecords(Long userId) {
        return borrowRecordRepository.findByUserId(userId);
    }

    /**
     * 获取图书借阅记录
     */
    public List<BorrowRecord> getBookBorrowRecords(Long bookId) {
        return borrowRecordRepository.findByBookId(bookId);
    }

    /**
     * 获取全馆借阅流水（管理端）
     * @param status active=借阅中，returned=已归还，其他/空=全部
     */
    public List<BorrowRecord> getAllBorrowRecords(String status) {
        if ("active".equalsIgnoreCase(status)) {
            return borrowRecordRepository.findByReturnedAtIsNull();
        }
        if ("returned".equalsIgnoreCase(status)) {
            return borrowRecordRepository.findAll().stream()
                    .filter(r -> r.getReturnedAt() != null)
                    .collect(java.util.stream.Collectors.toList());
        }
        return borrowRecordRepository.findAll();
    }
}
