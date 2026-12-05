package com.talentotech.backend_java.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.talentotech.backend_java.model.Order;

public record OrderResponse(
        String publicId,
        String status,
        String customerEmail,
        AddressResponse shippingAddress,
        List<OrderItemResponse> items,
        BigDecimal subtotal,
        BigDecimal shippingCost,
        BigDecimal discount,
        BigDecimal total,
        String currency,
        String notes,
        LocalDateTime createdAt) {

    public static OrderResponse from(Order order) {
        return new OrderResponse(
                order.getPublicId(),
                order.getStatus().name(),
                order.getCustomerEmail(),
                AddressResponse.from(order.getShippingAddress()),
                order.getItems().stream().map(OrderItemResponse::from).toList(),
                order.getSubtotal(),
                order.getShippingCost(),
                order.getDiscount(),
                order.getTotal(),
                order.getCurrency(),
                order.getNotes(),
                order.getCreatedAt());
    }
}
