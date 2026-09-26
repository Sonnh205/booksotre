package com.bookstore.config;

import com.bookstore.entity.Book;
import com.bookstore.entity.Order;
import com.bookstore.entity.OrderItem;
import com.bookstore.entity.User;
import com.bookstore.repository.BookRepository;
import com.bookstore.repository.OrderRepository;
import com.bookstore.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Component
public class HistoricalDataSeeder implements CommandLineRunner {
    private static final String SEED_USERNAME = "history-seed-customer-001";

    private final BookRepository bookRepository;
    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final PasswordEncoder passwordEncoder;
    private final boolean enabled;

    public HistoricalDataSeeder(BookRepository bookRepository,
                                UserRepository userRepository,
                                OrderRepository orderRepository,
                                PasswordEncoder passwordEncoder,
                                @Value("${app.seed.historical-data:false}") boolean enabled) {
        this.bookRepository = bookRepository;
        this.userRepository = userRepository;
        this.orderRepository = orderRepository;
        this.passwordEncoder = passwordEncoder;
        this.enabled = enabled;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!enabled || userRepository.findByUsername(SEED_USERNAME).isPresent()) {
            return;
        }

        List<Book> books = createBooks();
        List<User> customers = createCustomers();
        createOrders(books, customers);
    }

    private List<Book> createBooks() {
        String[] titles = {
            "Clean Code", "The Pragmatic Programmer", "Domain-Driven Design",
            "Java Concurrency in Practice", "Effective Java", "Design Patterns",
            "Refactoring", "The Mythical Man-Month", "Introduction to Algorithms",
            "The Art of Computer Programming", "Head First Java", "Spring in Action"
        };
        List<Book> books = new ArrayList<>();
        LocalDateTime createdAt = LocalDateTime.now().minusYears(5);
        for (int index = 0; index < titles.length; index++) {
            Book book = new Book();
            book.setTitle(titles[index]);
            book.setAuthor("Demo Author " + (index + 1));
            book.setDescription("Historical demo book for bookstore reports.");
            book.setPrice(BigDecimal.valueOf(18 + index * 3L));
            book.setStockQuantity(20 + index * 2);
            book.setBorrowQuantity(5 + index);
            book.setCreatedAt(createdAt.plusMonths(index));
            book.setUpdatedAt(createdAt.plusMonths(index));
            books.add(book);
        }
        return bookRepository.saveAll(books);
    }

    private List<User> createCustomers() {
        List<User> customers = new ArrayList<>();
        LocalDateTime start = LocalDateTime.now().minusYears(5);
        for (int index = 0; index < 60; index++) {
            User customer = new User();
            customer.setUsername(index == 0 ? SEED_USERNAME : "history-customer-" + String.format("%03d", index + 1));
            customer.setEmail(customer.getUsername() + "@example.com");
            customer.setPassword(passwordEncoder.encode("Demo123"));
            customer.setFullName("Demo Customer " + (index + 1));
            customer.setPhone("090000" + String.format("%04d", index));
            customer.setAddress("Historical demo address " + (index + 1));
            customer.setRole("CUSTOMER");
            customer.setCreatedAt(start.plusDays(index * 30L));
            customer.setUpdatedAt(customer.getCreatedAt());
            customers.add(customer);
        }
        return userRepository.saveAll(customers);
    }

    private void createOrders(List<Book> books, List<User> customers) {
        List<Order> orders = new ArrayList<>();
        LocalDateTime start = LocalDateTime.now().minusYears(5);
        for (int index = 0; index < 120; index++) {
            Book book = books.get(index % books.size());
            User customer = customers.get(index % customers.size());
            int quantity = 1 + (index % 3);
            LocalDateTime orderDate = start.plusDays(index * 15L);

            Order order = new Order();
            order.setOrderNumber("HIST-" + String.format("%04d", index + 1));
            order.setUser(customer);
            order.setOrderDate(orderDate);
            order.setStatus("DELIVERED");
            order.setPaymentStatus("PAID");
            order.setPaymentMethod(index % 2 == 0 ? "CASH" : "CARD");
            order.setShippingAddress(customer.getAddress());
            order.setPhoneNumber(customer.getPhone());
            order.setTotalAmount(book.getPrice().multiply(BigDecimal.valueOf(quantity)));

            OrderItem item = new OrderItem();
            item.setOrder(order);
            item.setBook(book);
            item.setQuantity(quantity);
            item.setPrice(book.getPrice());
            order.getItems().add(item);
            orders.add(order);
        }
        orderRepository.saveAll(orders);
    }
}