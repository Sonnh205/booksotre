package com.bookstore.repository;

import com.bookstore.entity.ReturnHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReturnHistoryRepository extends JpaRepository<ReturnHistory, Long> {
    List<ReturnHistory> findByOrderId(Long orderId);
    List<ReturnHistory> findByReturnStatus(String status);
}