package com.bookstore.controller;

import com.bookstore.service.BookService;
import com.bookstore.service.OrderService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/staff")
@PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
public class StaffController {
    private final BookService bookService;
    private final OrderService orderService;

    public StaffController(BookService bookService, OrderService orderService) {
        this.bookService = bookService;
        this.orderService = orderService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("totalBooks", bookService.findAll().size());
        model.addAttribute("availableBooks", bookService.findAvailableBooks().size());
        model.addAttribute("totalOrders", orderService.findAll().size());
        return "staff/dashboard";
    }
}