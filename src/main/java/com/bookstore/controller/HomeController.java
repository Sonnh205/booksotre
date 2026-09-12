package com.bookstore.controller;

import com.bookstore.service.BookService;
import com.bookstore.service.CategoryService;
import com.bookstore.entity.Book;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Comparator;
import java.util.List;

@Controller
public class HomeController {
    
    private final BookService bookService;
    private final CategoryService categoryService;

    public HomeController(BookService bookService, CategoryService categoryService) {
        this.bookService = bookService;
        this.categoryService = categoryService;
    }

    /**
     * ✅ TRANG CHỦ - Hiển thị đầu tiên khi vào web
     * URL: http://localhost:8080/
     */
    @GetMapping({"/", "/home"})
    public String home(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String sort,
            Model model) {
        
        List<Book> books;
        if (keyword != null && !keyword.isEmpty()) {
            books = bookService.searchBooks(keyword);
            model.addAttribute("keyword", keyword);
        } else if (categoryId != null) {
            books = bookService.findByCategory(categoryId);
            model.addAttribute("selectedCategory", categoryId);
        } else {
            books = bookService.findAvailableBooks();
        }
        
        if ("price-asc".equals(sort)) {
            books.sort(Comparator.comparing(Book::getPrice));
        } else if ("price-desc".equals(sort)) {
            books.sort(Comparator.comparing(Book::getPrice).reversed());
        } else if ("title".equals(sort)) {
            books.sort(Comparator.comparing(Book::getTitle, String.CASE_INSENSITIVE_ORDER));
        }
        model.addAttribute("books", books);
        
        // Lấy danh sách categories
        model.addAttribute("categories", categoryService.findAll());
        
        // Thông tin trang
        model.addAttribute("pageTitle", "Trang chủ - Bookstore");
        
        return "home/index";
    }
    
    /**
     * Trang giới thiệu
     */
    @GetMapping("/about")
    public String about(Model model) {
        model.addAttribute("pageTitle", "Giới thiệu - Bookstore");
        return "home/about";
    }
    
    /**
     * Trang liên hệ
     */
    @GetMapping("/contact")
    public String contact(Model model) {
        model.addAttribute("pageTitle", "Liên hệ - Bookstore");
        return "home/contact";
    }
}