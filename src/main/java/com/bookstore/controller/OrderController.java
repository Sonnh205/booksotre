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
import org.springframework.web.bind.annotation.*;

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
        if ("ADMIN".equals(user.getRole()) || "STAFF".equals(user.getRole())) {
            model.addAttribute("orders", orderService.findAll());
        } else {
            model.addAttribute("orders", orderService.findByUser(user.getId()));
        }
        return "order/list";
    }

    @GetMapping("/checkout")
    public String checkout(Model model) {
        model.addAttribute("user", getCurrentUser());
        return "order/checkout";
    }

    @PostMapping("/checkout")
    public String processCheckout(@RequestParam String shippingAddress,
                                  @RequestParam String phoneNumber,
                                  @RequestParam String paymentMethod) {
        User user = getCurrentUser();
        Order order = orderService.createOrder(user, shippingAddress, phoneNumber, paymentMethod);
        return "redirect:/orders/" + order.getId();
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
        returnService.processReturn(orderNumber, reason, getCurrentUser().getUsername());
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