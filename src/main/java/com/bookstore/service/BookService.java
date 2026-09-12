package com.bookstore.service;

import com.bookstore.entity.Book;
import com.bookstore.entity.Category;
import com.bookstore.entity.Publisher;
import com.bookstore.repository.BookRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.beans.factory.annotation.Value;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class BookService {
    private final BookRepository bookRepository;
    private final CategoryService categoryService;
    private final PublisherService publisherService;
    @Value("${app.upload-dir:uploads}")
    private String uploadDir;

    public BookService(BookRepository bookRepository, CategoryService categoryService, PublisherService publisherService) {
        this.bookRepository = bookRepository;
        this.categoryService = categoryService;
        this.publisherService = publisherService;
    }

    public List<Book> findAll() {
        return bookRepository.findAll();
    }

    public Book findById(Long id) {
        return bookRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Book not found"));
    }

    public Book save(Book book, MultipartFile imageFile) throws IOException {
        if (imageFile != null && !imageFile.isEmpty()) {
            String imageUrl = saveImage(imageFile);
            book.setImageUrl(imageUrl);
        }
        
        if (book.getCategory() != null && book.getCategory().getId() != null) {
            Category category = categoryService.findById(book.getCategory().getId());
            book.setCategory(category);
        }
        
        if (book.getPublisher() != null && book.getPublisher().getId() != null) {
            Publisher publisher = publisherService.findById(book.getPublisher().getId());
            book.setPublisher(publisher);
        }
        
        book.setUpdatedAt(LocalDateTime.now());
        return bookRepository.save(book);
    }

    public void deleteById(Long id) {
        bookRepository.deleteById(id);
    }

    public List<Book> searchBooks(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return findAll();
        }
        return bookRepository.findByTitleContainingIgnoreCase(keyword.trim());
    }

    public List<Book> findByCategory(Long categoryId) {
        return bookRepository.findByCategoryId(categoryId);
    }

    public List<Book> findByPublisher(Long publisherId) {
        return bookRepository.findByPublisherId(publisherId);
    }

    public List<Book> findByPriceRange(BigDecimal minPrice, BigDecimal maxPrice) {
        return bookRepository.findByPriceRange(minPrice, maxPrice);
    }

    public List<Book> findAvailableBooks() {
        return bookRepository.findAvailableBooks();
    }

    public List<Book> findAvailableForBorrow() {
        return bookRepository.findAvailableForBorrow();
    }

    public boolean checkStock(Long bookId, int quantity) {
        Book book = findById(bookId);
        return book.getStockQuantity() >= quantity;
    }

    public void updateStock(Long bookId, int quantity) {
        Book book = findById(bookId);
        int newStock = book.getStockQuantity() + quantity;
        if (newStock < 0) {
            throw new RuntimeException("Insufficient stock!");
        }
        book.setStockQuantity(newStock);
        bookRepository.save(book);
    }

    public void reduceStock(Long bookId, int quantity) {
        Book book = findById(bookId);
        if (book.getStockQuantity() < quantity) {
            throw new RuntimeException("Insufficient stock!");
        }
        book.setStockQuantity(book.getStockQuantity() - quantity);
        bookRepository.save(book);
    }

    // ✅ THÊM METHOD restoreStock
    public void restoreStock(Long bookId, int quantity) {
        Book book = findById(bookId);
        book.setStockQuantity(book.getStockQuantity() + quantity);
        bookRepository.save(book);
    }

    public void updateBorrowQuantity(Long bookId, int quantity) {
        Book book = findById(bookId);
        int newBorrowQuantity = book.getBorrowQuantity() + quantity;
        if (newBorrowQuantity < 0) {
            throw new RuntimeException("Insufficient borrow quantity!");
        }
        book.setBorrowQuantity(newBorrowQuantity);
        bookRepository.save(book);
    }

    private String saveImage(MultipartFile imageFile) throws IOException {
        String originalName = imageFile.getOriginalFilename() == null ? "image" : imageFile.getOriginalFilename();
        String safeName = Paths.get(originalName).getFileName().toString().replaceAll("[^a-zA-Z0-9._-]", "_");
        String fileName = UUID.randomUUID() + "_" + safeName;
        
        Path uploadPath = Paths.get(uploadDir).toAbsolutePath().normalize();
        if (!Files.exists(uploadPath)) {
            Files.createDirectories(uploadPath);
        }
        
        Path filePath = uploadPath.resolve(fileName);
        Files.write(filePath, imageFile.getBytes());
        
        return "/uploads/" + fileName;
    }
}