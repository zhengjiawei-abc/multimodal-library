package com.library.repository;

import com.library.model.Book;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 图书数据访问层
 */
@Repository
public interface BookRepository extends JpaRepository<Book, Long> {

    /**
     * 查询热门图书 Top 10
     */
    @Query("SELECT b FROM Book b ORDER BY b.borrowCount DESC")
    List<Book> findTop10ByOrderByBorrowCountDesc();

    /**
     * 根据分类查询图书
     */
    List<Book> findByCategory(String category);

    /**
     * 根据ISBN查询图书
     */
    Book findByIsbn(String isbn);
}
