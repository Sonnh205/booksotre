package com.bookstore.controller;

import com.bookstore.entity.Book;
import com.bookstore.service.BookService;
import com.bookstore.service.CategoryService;
import com.bookstore.service.PublisherService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Controller
@RequestMapping("/books")
public class BookController {
    private final BookService bookService;
    private final CategoryService categoryService;
    private final PublisherService publisherService;

    public BookController(BookService bookService, CategoryService categoryService, PublisherService publisherService) {
        this.bookService = bookService;
        this.categoryService = categoryService;
        this.publisherService = publisherService;
    }

    @GetMapping
    public String listBooks(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId,
            Model model) {
        if (keyword != null && !keyword.isEmpty()) {
            model.addAttribute("books", bookService.searchBooks(keyword));
        } else if (categoryId != null) {
            model.addAttribute("books", bookService.findByCategory(categoryId));
        } else {
            model.addAttribute("books", bookService.findAll());
        }
        model.addAttribute("categories", categoryService.findAll());
        return "book/list";
    }

    @GetMapping("/{id}")
    public String bookDetail(@PathVariable Long id, Model model) {
        model.addAttribute("book", bookService.findById(id));
        return "book/detail";
    }

    @GetMapping("/create")
    public String showCreateForm(Model model) {
        model.addAttribute("book", new Book());
        model.addAttribute("categories", categoryService.findAll());
        model.addAttribute("publishers", publisherService.findAll());
        return "book/create";
    }

    @PostMapping("/save")
    public String saveBook(@ModelAttribute Book book, 
                           @RequestParam(value = "imageFile", required = false) MultipartFile imageFile) throws IOException {
        bookService.save(book, imageFile);
        return "redirect:/books";
    }

    @GetMapping("/edit/{id}")
    public String showEditForm(@PathVariable Long id, Model model) {
        model.addAttribute("book", bookService.findById(id));
        model.addAttribute("categories", categoryService.findAll());
        model.addAttribute("publishers", publisherService.findAll());
        return "book/edit";
    }

    @PostMapping("/update/{id}")
    public String updateBook(@PathVariable Long id, 
                             @ModelAttribute Book book,
                             @RequestParam(value = "imageFile", required = false) MultipartFile imageFile) throws IOException {
        book.setId(id);
        bookService.save(book, imageFile);
        return "redirect:/books";
    }

    @PostMapping("/delete/{id}")
    public String deleteBook(@PathVariable Long id) {
        bookService.deleteById(id);
        return "redirect:/books";
    }
}