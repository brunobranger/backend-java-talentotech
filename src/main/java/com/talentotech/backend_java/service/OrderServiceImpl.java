package com.talentotech.backend_java.service;

import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.talentotech.backend_java.dto.CheckoutRequest;
import com.talentotech.backend_java.exception.EmptyCartException;
import com.talentotech.backend_java.exception.OrderNotFoundException;
import com.talentotech.backend_java.model.Address;
import com.talentotech.backend_java.model.Cart;
import com.talentotech.backend_java.model.CartItem;
import com.talentotech.backend_java.model.Order;
import com.talentotech.backend_java.model.OrderItem;
import com.talentotech.backend_java.model.User;
import com.talentotech.backend_java.repository.OrderRepository;

@Service
public class OrderServiceImpl implements OrderService {
    private static final int MAX_PAGE_SIZE = 100;

    private final OrderRepository orderRepository;
    private final CartService cartService;
    private final InventoryService inventoryService;
    private final OrderAccessPolicy orderAccessPolicy;
    private final ApplicationEventPublisher eventPublisher;

    public OrderServiceImpl(OrderRepository orderRepository, CartService cartService,
            InventoryService inventoryService, OrderAccessPolicy orderAccessPolicy,
            ApplicationEventPublisher eventPublisher) {
        this.orderRepository = orderRepository;
        this.cartService = cartService;
        this.inventoryService = inventoryService;
        this.orderAccessPolicy = orderAccessPolicy;
        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional
    public Order checkout(String cartToken, CheckoutRequest request) {
        return checkout(cartToken, request, null);
    }

    @Override
    @Transactional
    public Order checkout(String cartToken, CheckoutRequest request, User user) {
        Cart cart = cartService.getActiveCartForUpdate(cartToken);
        if (cart.isEmpty()) {
            throw new EmptyCartException();
        }

        for (CartItem item : cart.getItems()) {
            inventoryService.decreaseStock(item.getProduct(), item.getQuantity());
        }

        Address shippingAddress = request.shippingAddress() != null
                ? request.shippingAddress().toAddress()
                : null;

        Order order = new Order(
                UUID.randomUUID().toString(),
                cart.getToken(),
                request.email(),
                request.notes(),
                user,
                shippingAddress);

        for (CartItem item : cart.getItems()) {
            order.addItem(item.getProduct(), item.getQuantity());
        }
        order.recalculateTotals();

        cart.markCheckedOut();
        Order saved = orderRepository.save(order);
        eventPublisher.publishEvent(new OrderPlacedEvent(saved.getPublicId()));
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public Order getByPublicId(String publicId) {
        return orderRepository.findByPublicId(publicId)
                .orElseThrow(() -> new OrderNotFoundException(publicId));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Order> getByEmail(String email, int page, int size) {
        return orderRepository.findByCustomerEmailIgnoreCase(email,
                pageable(page, size, Sort.by("createdAt").descending()));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Order> getByUser(User user, int page, int size) {
        return orderRepository.findByUserId(user.getId(),
                pageable(page, size, Sort.by("createdAt").descending()));
    }

    @Override
    @Transactional
    public Order confirm(String publicId) {
        return confirm(publicId, null);
    }

    @Override
    @Transactional
    public Order confirm(String publicId, User actor) {
        Order order = getByPublicId(publicId);
        orderAccessPolicy.assertCanManage(order, actor);
        order.confirm();
        return orderRepository.save(order);
    }

    @Override
    @Transactional
    public Order cancel(String publicId) {
        return cancel(publicId, null);
    }

    @Override
    @Transactional
    public Order cancel(String publicId, User actor) {
        Order order = getByPublicId(publicId);
        orderAccessPolicy.assertCanManage(order, actor);
        order.cancel();
        for (OrderItem item : order.getItems()) {
            inventoryService.increaseStock(item.getProduct(), item.getQuantity());
        }
        return orderRepository.save(order);
    }

    private Pageable pageable(int page, int size, Sort sort) {
        if (page < 0) {
            throw new IllegalArgumentException("Page must be zero or positive");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("Size must be between 1 and " + MAX_PAGE_SIZE);
        }
        return PageRequest.of(page, size, sort);
    }
}
