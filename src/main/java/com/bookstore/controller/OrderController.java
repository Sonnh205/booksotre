package com.bookstore.controller;

import com.bookstore.entity.Order;
import com.bookstore.entity.User;
import com.bookstore.service.OrderService;
import com.bookstore.service.ReturnService;
import com.bookstore.service.UserService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/orders")
public class OrderController {
    private final OrderService orderService;
    private final UserService userService;
    private final ReturnService returnService;

    public OrderController(OrderService orderService, UserService userService, ReturnService returnService) {
        this.orderService = orderService;
        this.userService = userService;
        this.returnService = returnService;
    }

    private User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return userService.findByUsername(auth.getName());
    }

    @GetMapping
    public String listOrders(Model model) {
        User user = getCurrentUser();
        List<Order> orders;
        if ("ADMIN".equals(user.getRole()) || "STAFF".equals(user.getRole())) {
            orders = orderService.findAll();
        } else {
            orders = orderService.findByUser(user.getId());
        }
        model.addAttribute("orders", orders);
        Map<Long, com.bookstore.entity.ReturnHistory> returnRequests = new HashMap<>();
        for (Order order : orders) {
            returnRequests.put(order.getId(), returnService.findByOrderId(order.getId()));
        }
        model.addAttribute("returnRequests", returnRequests);
        return "order/list";
    }

    @GetMapping("/checkout")
    public String checkout(Model model, @ModelAttribute("errorMessage") String errorMessage) {
        User user = getCurrentUser();
        if (user.getCart() == null || user.getCart().getItems().isEmpty()) {
            model.addAttribute("errorMessage", "Giỏ hàng đang trống. Vui lòng chọn sách trước khi thanh toán.");
        } else if (errorMessage != null && !errorMessage.isBlank()) {
            model.addAttribute("errorMessage", errorMessage);
        }
        model.addAttribute("user", user);
        return "order/checkout";
    }

    @PostMapping("/checkout")
    public String processCheckout(@RequestParam String shippingAddress,
                                  @RequestParam String phoneNumber,
                                  @RequestParam String paymentMethod,
                                  RedirectAttributes redirectAttributes) {
        try {
            if (shippingAddress == null || shippingAddress.isBlank()
                    || phoneNumber == null || phoneNumber.isBlank()
                    || paymentMethod == null || paymentMethod.isBlank()) {
                throw new IllegalArgumentException("Vui lòng nhập đầy đủ thông tin thanh toán.");
            }
            User user = getCurrentUser();
            Order order = orderService.createOrder(user, shippingAddress, phoneNumber, paymentMethod);
            redirectAttributes.addFlashAttribute("successMessage", "Đặt hàng thành công.");
            return "redirect:/orders/" + order.getId();
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/orders/checkout";
        }
    }

    @GetMapping("/{id}")
    public String orderDetail(@PathVariable Long id, Model model) {
        Order order = orderService.findById(id);
        assertCanAccess(order);
        model.addAttribute("order", order);
        return "order/detail";
    }

    @PostMapping("/update-status")
    public String updateStatus(@RequestParam Long orderId, 
                               @RequestParam String status) {
        requireAdmin();
        orderService.updateOrderStatus(orderId, status);
        return "redirect:/orders";
    }

    @GetMapping("/return/{orderNumber}")
    public String returnForm(@PathVariable String orderNumber, Model model) {
        Order order = orderService.findByOrderNumber(orderNumber);
        assertCanAccess(order);
        model.addAttribute("order", order);
        model.addAttribute("returnRequest", new com.bookstore.entity.ReturnHistory());
        return "order/return-form";
    }

    @PostMapping("/return/{orderNumber}")
    public String processReturn(@PathVariable String orderNumber, @RequestParam String reason) {
        Order order = orderService.findByOrderNumber(orderNumber);
        assertCanAccess(order);
        if (!"CUSTOMER".equals(getCurrentUser().getRole())) {
            throw new org.springframework.security.access.AccessDeniedException("Only customers can request a return");
        }
        returnService.requestReturn(orderNumber, reason);
        return "redirect:/orders";
    }

    @PostMapping("/return/approve")
    public String approveReturn(@RequestParam Long returnId) {
        requireAdmin();
        returnService.approveReturn(returnId, getCurrentUser().getUsername());
        return "redirect:/orders";
    }

    private void assertCanAccess(Order order) {
        User user = getCurrentUser();
        if (!"ADMIN".equals(user.getRole()) && !order.getUser().getId().equals(user.getId())) {
            throw new org.springframework.security.access.AccessDeniedException("You cannot access this order");
        }
    }

    private void requireAdmin() {
        String role = getCurrentUser().getRole();
        if (!"ADMIN".equals(role) && !"STAFF".equals(role)) {
            throw new org.springframework.security.access.AccessDeniedException("Only administrators and staff can update order status");
        }
    }
}