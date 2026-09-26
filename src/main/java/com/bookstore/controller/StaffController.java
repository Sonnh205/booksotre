package com.bookstore.controller;

import com.bookstore.service.BookService;
import com.bookstore.service.OrderService;
import com.bookstore.service.UserService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.time.LocalDateTime;

@Controller
@RequestMapping("/staff")
@PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
public class StaffController {
    private final BookService bookService;
    private final OrderService orderService;
    private final UserService userService;

    public StaffController(BookService bookService, OrderService orderService, UserService userService) {
        this.bookService = bookService;
        this.orderService = orderService;
        this.userService = userService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("totalBooks", bookService.findAll().size());
        model.addAttribute("availableBooks", bookService.findAvailableBooks().size());
        model.addAttribute("totalOrders", orderService.findAll().size());
        return "staff/dashboard";
    }

    @GetMapping("/reports")
    public String reports(Model model) {
        LocalDateTime startOfMonth = LocalDateTime.now().withDayOfMonth(1).withHour(0).withMinute(0);
        LocalDateTime endOfMonth = LocalDateTime.now();

        try {
            model.addAttribute("revenueMonth", orderService.getRevenue(startOfMonth, endOfMonth));
        } catch (Exception e) {
            model.addAttribute("revenueMonth", 0);
        }

        model.addAttribute("totalBooks", bookService.findAll().size());
        model.addAttribute("availableBooks", bookService.findAvailableBooks().size());
        model.addAttribute("totalOrders", orderService.findAll().size());
        model.addAttribute("totalUsers", userService.countUsers());
        model.addAttribute("totalCustomers", userService.countByRole("CUSTOMER"));
        model.addAttribute("totalStaff", userService.countByRole("STAFF"));
        model.addAttribute("newUsersThisMonth", userService.countCreatedAfter(startOfMonth));

        return "staff/reports";
    }
}