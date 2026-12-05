package com.talentotech.backend_java.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.talentotech.backend_java.model.Cart;

public record CartResponse(
        Long id,
        String token,
        String status,
        List<CartItemResponse> items,
        BigDecimal subtotal,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        LocalDateTime checkedOutAt) {

    public static CartResponse from(Cart cart) {
        return new CartResponse(
                cart.getId(),
                cart.getToken(),
                cart.getStatus().name(),
                cart.getItems().stream().map(CartItemResponse::from).toList(),
                cart.calculateSubtotal(),
                cart.getCreatedAt(),
                cart.getUpdatedAt(),
                cart.getCheckedOutAt());
    }
}
