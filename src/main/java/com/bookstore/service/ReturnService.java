package com.bookstore.service;

import com.bookstore.entity.Order;
import com.bookstore.entity.OrderItem;
import com.bookstore.entity.ReturnHistory;
import com.bookstore.repository.ReturnHistoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
@Transactional
public class ReturnService {
    private final ReturnHistoryRepository returnHistoryRepository;
    private final OrderService orderService;
    private final BookService bookService;

    public ReturnService(ReturnHistoryRepository returnHistoryRepository, 
                         OrderService orderService, 
                         BookService bookService) {
        this.returnHistoryRepository = returnHistoryRepository;
        this.orderService = orderService;
        this.bookService = bookService;
    }

    public ReturnHistory processReturn(String orderNumber, String reason, String processedBy) {
        Order order = orderService.findByOrderNumber(orderNumber);

        // Check if order can be returned
        if (!"DELIVERED".equals(order.getStatus()) && !"CONFIRMED".equals(order.getStatus())) {
            throw new RuntimeException("Only delivered or confirmed orders can be returned");
        }

        // Check return period (15 days)
        LocalDateTime deadline = order.getOrderDate().plusDays(15);
        if (LocalDateTime.now().isAfter(deadline)) {
            throw new RuntimeException("Return period has expired (15 days)");
        }

        // Create return history
        ReturnHistory returnHistory = new ReturnHistory();
        returnHistory.setOrder(order);
        returnHistory.setReason(reason);
        returnHistory.setReturnStatus("APPROVED");
        returnHistory.setRefundAmount(calculateRefundAmount(order));
        returnHistory.setProcessedBy(processedBy);
        returnHistory.setReturnDate(LocalDateTime.now());

        // Update order status
        order.setStatus("RETURNED");
        orderService.updateOrderStatus(order.getId(), "RETURNED");

        // ✅ SỬA: Dùng restoreStock thay vì updateStock
        for (OrderItem item : order.getItems()) {
            bookService.restoreStock(item.getBook().getId(), item.getQuantity());
        }

        return returnHistoryRepository.save(returnHistory);
    }

    private BigDecimal calculateRefundAmount(Order order) {
        // Full refund
        return order.getTotalAmount();
    }
}