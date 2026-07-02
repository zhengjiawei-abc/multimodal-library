package com.library.controller;

import com.library.dto.borrow.*;
import com.library.model.BorrowRecord;
import com.library.service.BorrowService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;

/**
 * 借还书控制器
 */
@RestController
@RequestMapping("/borrow")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class BorrowController {

    private final BorrowService borrowService;

    /**
     * 借书
     */
    @PostMapping
    public ResponseEntity<BorrowRecord> borrowBook(@Valid @RequestBody BorrowRequest request) {
        try {
            BorrowRecord record = borrowService.borrowBook(request.getUserId(), request.getBookId());
            return ResponseEntity.ok(record);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * 还书
     */
    @PostMapping("/return")
    public ResponseEntity<BorrowRecord> returnBook(@Valid @RequestBody ReturnRequest request) {
        try {
            BorrowRecord record = borrowService.returnBook(request.getUserId(), request.getBookId());
            return ResponseEntity.ok(record);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * 获取用户借阅记录
     */
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<BorrowRecord>> getUserBorrowRecords(@PathVariable Long userId) {
        List<BorrowRecord> records = borrowService.getUserBorrowRecords(userId);
        return ResponseEntity.ok(records);
    }

    /**
     * 获取图书借阅记录
     */
    @GetMapping("/book/{bookId}")
    public ResponseEntity<List<BorrowRecord>> getBookBorrowRecords(@PathVariable Long bookId) {
        List<BorrowRecord> records = borrowService.getBookBorrowRecords(bookId);
        return ResponseEntity.ok(records);
    }

    /**
     * 获取全馆借阅流水（管理端）
     * @param status 可选过滤：active=借阅中，returned=已归还，留空=全部
     */
    @GetMapping("/all")
    public ResponseEntity<List<BorrowRecord>> getAllBorrowRecords(
            @RequestParam(required = false) String status) {
        return ResponseEntity.ok(borrowService.getAllBorrowRecords(status));
    }
}
