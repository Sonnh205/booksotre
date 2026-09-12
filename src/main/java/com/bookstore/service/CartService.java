package com.bookstore.service;

import com.bookstore.entity.Book;
import com.bookstore.entity.Cart;
import com.bookstore.entity.CartItem;
import com.bookstore.entity.User;
import com.bookstore.repository.CartRepository;
import com.bookstore.repository.CartItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@Transactional
public class CartService {
    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final BookService bookService;

    public CartService(CartRepository cartRepository, CartItemRepository cartItemRepository, BookService bookService) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.bookService = bookService;
    }

    public Cart getCartByUser(User user) {
        return cartRepository.findByUserId(user.getId())
            .orElseGet(() -> createCart(user));
    }

    public Cart createCart(User user) {
        Cart cart = new Cart();
        cart.setUser(user);
        cart.setTotalAmount(BigDecimal.ZERO);
        return cartRepository.save(cart);
    }

    public Cart addToCart(User user, Long bookId, int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero");
        }
        Cart cart = getCartByUser(user);
        Book book = bookService.findById(bookId);
        
        // Check stock
        int requestedQuantity = quantity;
        CartItem existingItem = cart.getItems().stream()
            .filter(item -> item.getBook().getId().equals(bookId))
            .findFirst()
            .orElse(null);
        if (existingItem != null) {
            requestedQuantity += existingItem.getQuantity();
        }
        if (!bookService.checkStock(bookId, requestedQuantity)) {
            throw new RuntimeException("Not enough stock!");
        }

        // Check if book already in cart
        if (existingItem != null) {
            existingItem.setQuantity(existingItem.getQuantity() + quantity);
            cartItemRepository.save(existingItem);
        } else {
            CartItem item = new CartItem();
            item.setCart(cart);
            item.setBook(book);
            item.setQuantity(quantity);
            item.setPrice(book.getPrice());
            cart.getItems().add(item);
            cartItemRepository.save(item);
        }

        updateTotalAmount(cart);
        return cartRepository.save(cart);
    }

    public Cart removeFromCart(User user, Long cartItemId) {
        Cart cart = getCartByUser(user);
        CartItem item = cartItemRepository.findById(cartItemId)
            .orElseThrow(() -> new RuntimeException("Cart item not found"));
        if (!item.getCart().getId().equals(cart.getId())) {
            throw new org.springframework.security.access.AccessDeniedException("You cannot remove this cart item");
        }
        
        cart.getItems().remove(item);
        cartItemRepository.delete(item);
        updateTotalAmount(cart);
        return cartRepository.save(cart);
    }

    public Cart updateCartItemQuantity(User user, Long cartItemId, int quantity) {
        Cart cart = getCartByUser(user);
        CartItem item = cart.getItems().stream()
            .filter(i -> i.getId().equals(cartItemId))
            .findFirst()
            .orElseThrow(() -> new RuntimeException("Item not found in cart"));
        
        if (quantity <= 0) {
            cart.getItems().remove(item);
            cartItemRepository.delete(item);
        } else {
            if (!bookService.checkStock(item.getBook().getId(), quantity)) {
                throw new RuntimeException("Not enough stock!");
            }
            item.setQuantity(quantity);
            cartItemRepository.save(item);
        }
        
        updateTotalAmount(cart);
        return cartRepository.save(cart);
    }

    public void clearCart(User user) {
        Cart cart = getCartByUser(user);
        cartItemRepository.deleteByCartId(cart.getId());
        cart.getItems().clear();
        cart.setTotalAmount(BigDecimal.ZERO);
        cartRepository.save(cart);
    }

    private void updateTotalAmount(Cart cart) {
        BigDecimal total = cart.getItems().stream()
            .map(item -> item.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        cart.setTotalAmount(total);
    }

    public CartItem getCartItemById(Long id) {
        return cartItemRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Cart item not found"));
    }
}