package com.bookstore.controller;

import com.bookstore.entity.User;
import com.bookstore.service.BookService;
import com.bookstore.service.OrderService;
import com.bookstore.service.UserService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {
    private final UserService userService;
    private final BookService bookService;
    private final OrderService orderService;

    public AdminController(UserService userService, BookService bookService, OrderService orderService) {
        this.userService = userService;
        this.bookService = bookService;
        this.orderService = orderService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        // Thống kê người dùng
        model.addAttribute("totalUsers", userService.countUsers());
        model.addAttribute("totalBooks", bookService.findAll().size());
        model.addAttribute("totalOrders", orderService.findAll().size());
        
        // Thống kê doanh thu
        LocalDateTime startOfDay = LocalDateTime.now().withHour(0).withMinute(0).withSecond(0);
        LocalDateTime endOfDay = LocalDateTime.now().withHour(23).withMinute(59).withSecond(59);
        
        try {
            model.addAttribute("revenueToday", orderService.getRevenue(startOfDay, endOfDay));
        } catch (Exception e) {
            model.addAttribute("revenueToday", 0);
        }
        
        return "admin/dashboard";
    }

    @GetMapping("/users")
    public String users(@RequestParam(required = false) String keyword, Model model) {
        List<User> users;
        if (keyword != null && !keyword.isEmpty()) {
            try {
                users = List.of(userService.findByUsername(keyword));
            } catch (RuntimeException ex) {
                users = List.of();
            }
        } else {
            users = userService.findAll();
        }
        model.addAttribute("users", users);
        model.addAttribute("keyword", keyword);
        return "admin/users";
    }

    @GetMapping("/users/edit/{id}")
    public String editUser(@PathVariable Long id, Model model) {
        User user = userService.findById(id);
        model.addAttribute("user", user);
        return "admin/user-edit";
    }

    @PostMapping("/users/update/{id}")
    public String updateUser(@PathVariable Long id, 
                             @RequestParam String fullName,
                             @RequestParam String phone,
                             @RequestParam String address,
                             @RequestParam String email,
                             @RequestParam String role) {
        User user = userService.findById(id);
        user.setFullName(fullName);
        user.setPhone(phone);
        user.setAddress(address);
        user.setEmail(email);
        user.setRole(role);
        userService.updateUser(id, user);
        return "redirect:/admin/users";
    }

    @GetMapping("/users/delete/{id}")
    public String deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
        return "redirect:/admin/users";
    }

    @GetMapping("/reports")
    public String reports(Model model) {
        // Thống kê doanh thu tháng
        LocalDateTime startOfMonth = LocalDateTime.now().withDayOfMonth(1).withHour(0).withMinute(0);
        LocalDateTime endOfMonth = LocalDateTime.now();
        
        try {
            model.addAttribute("revenueMonth", orderService.getRevenue(startOfMonth, endOfMonth));
        } catch (Exception e) {
            model.addAttribute("revenueMonth", 0);
        }
        
        // Thống kê số lượng sách
        model.addAttribute("totalBooks", bookService.findAll().size());
        model.addAttribute("availableBooks", bookService.findAvailableBooks().size());
        model.addAttribute("totalUsers", userService.countUsers());
        model.addAttribute("totalOrders", orderService.findAll().size());
        
        return "admin/reports";
    }
}