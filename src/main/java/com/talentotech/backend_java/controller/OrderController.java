package com.talentotech.backend_java.controller;

import java.net.URI;

import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.talentotech.backend_java.config.CurrentCart;
import com.talentotech.backend_java.config.CurrentUser;
import com.talentotech.backend_java.dto.CheckoutRequest;
import com.talentotech.backend_java.dto.OrderResponse;
import com.talentotech.backend_java.dto.PageResponse;
import com.talentotech.backend_java.model.Cart;
import com.talentotech.backend_java.model.Order;
import com.talentotech.backend_java.model.Role;
import com.talentotech.backend_java.model.User;
import com.talentotech.backend_java.service.OrderService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@RestController
@RequestMapping("/api/orders")
@Validated
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    public ResponseEntity<OrderResponse> checkout(
            @CurrentCart Cart cart,
            @Valid @RequestBody CheckoutRequest request,
            @CurrentUser User user) {
        Order order = orderService.checkout(cart.getToken(), request, user);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{publicId}")
                .buildAndExpand(order.getPublicId())
                .toUri();
        return ResponseEntity.created(location).body(OrderResponse.from(order));
    }

    @GetMapping("/{publicId}")
    public OrderResponse getOrder(@PathVariable String publicId) {
        return OrderResponse.from(orderService.getByPublicId(publicId));
    }

    @GetMapping
    public PageResponse<OrderResponse> getOrders(
            @CurrentUser User user,
            @RequestParam(required = false) @Email String email,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        if (user == null) {
            throw new AccessDeniedException("Authentication is required");
        }
        Page<Order> orders = user.getRole() == Role.ADMIN && email != null && !email.isBlank()
                ? orderService.getByEmail(email, page, size)
                : orderService.getByUser(user, page, size);
        return PageResponse.from(orders, OrderResponse::from);
    }

    @PatchMapping("/{publicId}/confirm")
    public OrderResponse confirmOrder(@PathVariable String publicId, @CurrentUser User actor) {
        return OrderResponse.from(orderService.confirm(publicId, actor));
    }

    @PatchMapping("/{publicId}/cancel")
    public OrderResponse cancelOrder(@PathVariable String publicId, @CurrentUser User actor) {
        return OrderResponse.from(orderService.cancel(publicId, actor));
    }
}
