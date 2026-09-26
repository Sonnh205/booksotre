package com.bookstore.service;

import com.bookstore.entity.Order;
import com.bookstore.entity.OrderItem;
import com.bookstore.entity.ReturnHistory;
import com.bookstore.repository.ReturnHistoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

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

    public ReturnHistory requestReturn(String orderNumber, String reason) {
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

        List<ReturnHistory> existingRequests = returnHistoryRepository.findByOrderId(order.getId());
        if (!existingRequests.isEmpty()) {
            throw new RuntimeException("A return request already exists for this order");
        }

        ReturnHistory returnHistory = new ReturnHistory();
        returnHistory.setOrder(order);
        returnHistory.setReason(reason);
        returnHistory.setReturnStatus("PROCESSING");

        return returnHistoryRepository.save(returnHistory);
    }

    public ReturnHistory approveReturn(Long returnId, String processedBy) {
        ReturnHistory returnHistory = returnHistoryRepository.findById(returnId)
                .orElseThrow(() -> new RuntimeException("Return request not found"));
        if (!"PROCESSING".equals(returnHistory.getReturnStatus())) {
            throw new RuntimeException("This return request has already been processed");
        }

        Order order = returnHistory.getOrder();
        if (!"DELIVERED".equals(order.getStatus()) && !"CONFIRMED".equals(order.getStatus())) {
            throw new RuntimeException("Only delivered or confirmed orders can be returned");
        }

        returnHistory.setReturnStatus("APPROVED");
        returnHistory.setRefundAmount(calculateRefundAmount(order));
        returnHistory.setProcessedBy(processedBy);
        orderService.updateOrderStatus(order.getId(), "RETURNED");

        for (OrderItem item : order.getItems()) {
            bookService.restoreStock(item.getBook().getId(), item.getQuantity());
        }

        return returnHistoryRepository.save(returnHistory);
    }

    public ReturnHistory findByOrderId(Long orderId) {
        return returnHistoryRepository.findByOrderId(orderId).stream().findFirst().orElse(null);
    }

    private BigDecimal calculateRefundAmount(Order order) {
        // Full refund
        return order.getTotalAmount();
    }
}