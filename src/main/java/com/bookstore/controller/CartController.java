package com.bookstore.controller;

import com.bookstore.entity.User;
import com.bookstore.service.CartService;
import com.bookstore.service.UserService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/cart")
public class CartController {
    private final CartService cartService;
    private final UserService userService;

    public CartController(CartService cartService, UserService userService) {
        this.cartService = cartService;
        this.userService = userService;
    }

    private User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return userService.findByUsername(auth.getName());
    }

    @GetMapping
    public String viewCart(Model model) {
        User user = getCurrentUser();
        model.addAttribute("cart", cartService.getCartByUser(user));
        return "cart/cart";
    }

    @PostMapping("/add")
    public String addToCart(@RequestParam Long bookId,
                            @RequestParam(defaultValue = "1") int quantity,
                            RedirectAttributes redirectAttributes) {
        try {
            User user = getCurrentUser();
            cartService.addToCart(user, bookId, quantity);
            redirectAttributes.addFlashAttribute("successMessage", "Đã thêm sách vào giỏ hàng.");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/cart";
    }

    @PostMapping("/buy-now")
    public String buyNow(@RequestParam Long bookId,
                         @RequestParam(defaultValue = "1") int quantity,
                         RedirectAttributes redirectAttributes) {
        try {
            User user = getCurrentUser();
            cartService.addToCart(user, bookId, quantity);
            return "redirect:/orders/checkout";
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/books/" + bookId;
        }
    }

    @PostMapping("/update")
    public String updateCartItem(@RequestParam Long cartItemId, 
                                 @RequestParam int quantity,
                                 RedirectAttributes redirectAttributes) {
        try {
            User user = getCurrentUser();
            cartService.updateCartItemQuantity(user, cartItemId, quantity);
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/cart";
    }

    @GetMapping("/remove/{cartItemId}")
    public String removeFromCart(@PathVariable Long cartItemId) {
        User user = getCurrentUser();
        cartService.removeFromCart(user, cartItemId);
        return "redirect:/cart";
    }

    @GetMapping("/clear")
    public String clearCart() {
        User user = getCurrentUser();
        cartService.clearCart(user);
        return "redirect:/cart";
    }
}