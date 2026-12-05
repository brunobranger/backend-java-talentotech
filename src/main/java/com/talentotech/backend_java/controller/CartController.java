package com.talentotech.backend_java.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.talentotech.backend_java.config.CurrentCart;
import com.talentotech.backend_java.config.CurrentUser;
import com.talentotech.backend_java.dto.AddCartItemRequest;
import com.talentotech.backend_java.dto.CartResponse;
import com.talentotech.backend_java.dto.UpdateCartItemRequest;
import com.talentotech.backend_java.model.Cart;
import com.talentotech.backend_java.model.User;
import com.talentotech.backend_java.service.CartService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/carts")
@Validated
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @PostMapping
    public ResponseEntity<CartResponse> createCart(@CurrentUser User user) {
        Cart cart = user != null ? cartService.getOrCreateForUser(user) : cartService.createCart();
        return ResponseEntity.status(HttpStatus.CREATED).body(CartResponse.from(cart));
    }

    @GetMapping("/current")
    public CartResponse getCurrentCart(@CurrentCart Cart cart) {
        return CartResponse.from(cart);
    }

    @PostMapping("/current/items")
    public CartResponse addItem(@CurrentCart Cart cart, @Valid @RequestBody AddCartItemRequest request) {
        return CartResponse.from(cartService.addItem(cart, request.productId(), request.quantity()));
    }

    @PatchMapping("/current/items/{itemId}")
    public CartResponse updateItem(@CurrentCart Cart cart, @PathVariable Long itemId,
            @Valid @RequestBody UpdateCartItemRequest request) {
        return CartResponse.from(cartService.updateItem(cart, itemId, request.quantity()));
    }

    @DeleteMapping("/current/items/{itemId}")
    public CartResponse removeItem(@CurrentCart Cart cart, @PathVariable Long itemId) {
        return CartResponse.from(cartService.removeItem(cart, itemId));
    }

    @DeleteMapping("/current/items")
    public CartResponse clearCart(@CurrentCart Cart cart) {
        return CartResponse.from(cartService.clear(cart));
    }
}
