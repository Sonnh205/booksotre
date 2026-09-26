package com.bookstore.repository;

import com.bookstore.entity.Borrow;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;

public interface BorrowRepository extends JpaRepository<Borrow, Long> {
    List<Borrow> findByUserId(Long userId);
    List<Borrow> findByBookId(Long bookId);
    List<Borrow> findByStatus(String status);
    List<Borrow> findByDueDateBeforeAndStatus(LocalDateTime date, String status);
    List<Borrow> findByUserIdAndStatus(Long userId, String status);
    List<Borrow> findByUserIdAndStatusIn(Long userId, List<String> statuses);

}