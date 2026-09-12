package com.bookstore.controller;

import com.bookstore.entity.User;
import com.bookstore.service.BorrowService;
import com.bookstore.service.UserService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/borrow")
public class BorrowController {
    private final BorrowService borrowService;
    private final UserService userService;

    public BorrowController(BorrowService borrowService, UserService userService) {
        this.borrowService = borrowService;
        this.userService = userService;
    }

    private User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return userService.findByUsername(auth.getName());
    }

    @GetMapping
    public String listBorrows(Model model) {
        User user = getCurrentUser();
        if ("ADMIN".equals(user.getRole()) || "STAFF".equals(user.getRole())) {
            model.addAttribute("borrows", borrowService.findAll());
        } else {
            model.addAttribute("borrows", borrowService.findByUser(user.getId()));
        }
        return "borrow/list";
    }

    @GetMapping("/add/{bookId}")
    public String borrowBook(@PathVariable Long bookId, 
                            @RequestParam(defaultValue = "14") int days) {
        User user = getCurrentUser();
        borrowService.borrowBook(user, bookId, days);
        return "redirect:/borrow";
    }

    @GetMapping("/return/{borrowId}")
    public String returnBook(@PathVariable Long borrowId) {
        borrowService.returnBook(getCurrentUser(), borrowId);
        return "redirect:/borrow";
    }

    @GetMapping("/extend/{borrowId}")
    public String extendBorrow(@PathVariable Long borrowId) {
        borrowService.extendBorrow(getCurrentUser(), borrowId);
        return "redirect:/borrow";
    }
}