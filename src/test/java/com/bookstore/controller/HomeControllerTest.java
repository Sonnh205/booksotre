package com.bookstore.controller;

import com.bookstore.entity.Book;
import com.bookstore.service.BookService;
import com.bookstore.service.CategoryService;
import org.junit.jupiter.api.Test;
import org.springframework.ui.ExtendedModelMap;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class HomeControllerTest {
    @Test
    void homeSortsBooksByPriceDescending() {
        BookService bookService = mock(BookService.class);
        CategoryService categoryService = mock(CategoryService.class);
        Book expensive = book("Expensive", "20.00");
        Book affordable = book("Affordable", "5.00");
        when(bookService.findAvailableBooks()).thenReturn(new ArrayList<>(List.of(affordable, expensive)));
        when(categoryService.findAll()).thenReturn(List.of());

        HomeController controller = new HomeController(bookService, categoryService);
        ExtendedModelMap model = new ExtendedModelMap();

        assertEquals("home/index", controller.home(null, null, "price-desc", model));
        @SuppressWarnings("unchecked")
        List<Book> books = (List<Book>) model.getAttribute("books");
        assertEquals(expensive, books.get(0));
        assertEquals(affordable, books.get(1));
    }

    private Book book(String title, String price) {
        Book book = new Book();
        book.setTitle(title);
        book.setPrice(new BigDecimal(price));
        return book;
    }
}
