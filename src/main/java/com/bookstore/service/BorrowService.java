package com.bookstore.service;

import com.bookstore.entity.Book;
import com.bookstore.entity.Borrow;
import com.bookstore.entity.User;
import com.bookstore.repository.BorrowRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class BorrowService {
    private final BorrowRepository borrowRepository;
    private final BookService bookService;

    public BorrowService(BorrowRepository borrowRepository, BookService bookService) {
        this.borrowRepository = borrowRepository;
        this.bookService = bookService;
    }

    public Borrow borrowBook(User user, Long bookId, int durationDays) {
        Book book = bookService.findById(bookId);
        
        // Check if book is available for borrow
        if (book.getBorrowQuantity() <= 0) {
            throw new RuntimeException("Book is not available for borrowing");
        }

        // Check if user already borrowed this book
        List<Borrow> userBorrows = borrowRepository.findByUserIdAndStatusIn(
            user.getId(), List.of("BORROWED", "EXTENDED"));
        if (userBorrows.stream().anyMatch(b -> b.getBook().getId().equals(bookId))) {
            throw new RuntimeException("You already borrowed this book");
        }

        // Check max borrow limit (e.g., 5 books at a time)
        if (userBorrows.size() >= 5) {
            throw new RuntimeException("You have reached the maximum borrow limit (5 books)");
        }

        Borrow borrow = new Borrow();
        borrow.setUser(user);
        borrow.setBook(book);
        borrow.setBorrowDate(LocalDateTime.now());
        borrow.setDueDate(LocalDateTime.now().plusDays(durationDays));
        borrow.setStatus("BORROWED");

        // Reduce borrow quantity
        bookService.updateBorrowQuantity(bookId, -1);

        return borrowRepository.save(borrow);
    }

    public Borrow returnBook(User user, Long borrowId) {
        Borrow borrow = findById(borrowId);
        assertCanManage(user, borrow);
        
        if (!"BORROWED".equals(borrow.getStatus()) && !"EXTENDED".equals(borrow.getStatus())) {
            throw new RuntimeException("This book has already been returned");
        }

        borrow.setReturnDate(LocalDateTime.now());
        borrow.setStatus("RETURNED");

        // Restore borrow quantity
        Book book = borrow.getBook();
        bookService.updateBorrowQuantity(book.getId(), 1);

        return borrowRepository.save(borrow);
    }

    public Borrow extendBorrow(User user, Long borrowId) {
        Borrow borrow = findById(borrowId);
        assertCanManage(user, borrow);
        
        if (!"BORROWED".equals(borrow.getStatus())) {
            throw new RuntimeException("Cannot extend a returned book");
        }

        if (borrow.getExtendedCount() >= 2) {
            throw new RuntimeException("Maximum extension reached (2 times)");
        }

        // Extend by 7 days
        borrow.setDueDate(borrow.getDueDate().plusDays(7));
        borrow.setExtendedCount(borrow.getExtendedCount() + 1);
        borrow.setStatus("EXTENDED");

        return borrowRepository.save(borrow);
    }

    public Borrow findById(Long id) {
        return borrowRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Borrow record not found"));
    }

    public List<Borrow> findByUser(Long userId) {
        return borrowRepository.findByUserId(userId);
    }

    public List<Borrow> findOverdueBooks() {
        return borrowRepository.findByDueDateBeforeAndStatus(LocalDateTime.now(), "BORROWED");
    }

    public List<Borrow> findAll() {
        return borrowRepository.findAll();
    }

    private void assertCanManage(User user, Borrow borrow) {
        if (!"ADMIN".equals(user.getRole()) && !borrow.getUser().getId().equals(user.getId())) {
            throw new org.springframework.security.access.AccessDeniedException("You cannot manage this borrow record");
        }
    }
}