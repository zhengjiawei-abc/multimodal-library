package com.library.repository;

import com.library.model.BorrowRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 借阅记录数据访问层
 */
@Repository
public interface BorrowRecordRepository extends JpaRepository<BorrowRecord, Long> {

    /**
     * 查询用户的借阅记录
     */
    List<BorrowRecord> findByUserId(Long userId);

    /**
     * 查询图书的借阅记录
     */
    List<BorrowRecord> findByBookId(Long bookId);

    /**
     * 查询用户对某本书未归还的借阅记录
     */
    List<BorrowRecord> findByUserIdAndBookIdAndReturnedAtIsNull(Long userId, Long bookId);

    /**
     * 查询所有未归还的借阅记录
     */
    List<BorrowRecord> findByReturnedAtIsNull();
}
