package com.talentotech.backend_java.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import com.talentotech.backend_java.dto.CheckoutRequest;
import com.talentotech.backend_java.exception.EmptyCartException;
import com.talentotech.backend_java.exception.InsufficientStockException;
import com.talentotech.backend_java.exception.InvalidOrderStateException;
import com.talentotech.backend_java.exception.OrderNotFoundException;
import com.talentotech.backend_java.model.Cart;
import com.talentotech.backend_java.model.CartStatus;
import com.talentotech.backend_java.model.Order;
import com.talentotech.backend_java.model.OrderStatus;
import com.talentotech.backend_java.model.Product;
import com.talentotech.backend_java.repository.OrderRepository;

@ExtendWith(MockitoExtension.class)
class OrderServiceImplTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private CartService cartService;

    @Mock
    private InventoryService inventoryService;

    @Mock
    private OrderAccessPolicy orderAccessPolicy;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private OrderServiceImpl orderService;

    @Test
    void checkoutCreatesPendingOrderAndChecksOutCart() {
        Product product = product(1L, "Camisa", "100.00", 10);
        Cart cart = new Cart("token");
        cart.addItem(product, 2);
        when(cartService.getActiveCartForUpdate("token")).thenReturn(cart);
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Order order = orderService.checkout("token", new CheckoutRequest("a@b.com", "nota"));

        assertEquals(OrderStatus.PENDING, order.getStatus());
        assertEquals("a@b.com", order.getCustomerEmail());
        assertEquals("ARS", order.getCurrency());
        assertEquals(new BigDecimal("200.00"), order.getSubtotal());
        assertEquals(new BigDecimal("200.00"), order.getTotal());
        assertEquals(1, order.getItems().size());
        assertEquals("Camisa", order.getItems().get(0).getProductName());
        assertEquals(CartStatus.CHECKED_OUT, cart.getStatus());
        verify(inventoryService).decreaseStock(product, 2);
        verify(eventPublisher).publishEvent(any(OrderPlacedEvent.class));
    }

    @Test
    void checkoutRejectsEmptyCart() {
        Cart cart = new Cart("token");
        when(cartService.getActiveCartForUpdate("token")).thenReturn(cart);

        assertThrows(EmptyCartException.class,
                () -> orderService.checkout("token", new CheckoutRequest("a@b.com", null)));
        verify(orderRepository, never()).save(any(Order.class));
        verify(inventoryService, never()).decreaseStock(any(Product.class), anyInt());
        verify(eventPublisher, never()).publishEvent(any(OrderPlacedEvent.class));
    }

    @Test
    void checkoutPropagatesInsufficientStockAndDoesNotCheckout() {
        Product product = product(1L, "Camisa", "100.00", 1);
        Cart cart = new Cart("token");
        cart.addItem(product, 2);
        when(cartService.getActiveCartForUpdate("token")).thenReturn(cart);
        doThrow(new InsufficientStockException("Camisa", 2))
                .when(inventoryService).decreaseStock(product, 2);

        assertThrows(InsufficientStockException.class,
                () -> orderService.checkout("token", new CheckoutRequest("a@b.com", null)));
        verify(orderRepository, never()).save(any(Order.class));
        assertEquals(CartStatus.ACTIVE, cart.getStatus());
        verify(eventPublisher, never()).publishEvent(any(OrderPlacedEvent.class));
    }

    @Test
    void confirmChangesPendingOrderToConfirmed() {
        Order order = order("uuid");
        when(orderRepository.findByPublicId("uuid")).thenReturn(Optional.of(order));
        when(orderRepository.save(order)).thenReturn(order);

        Order confirmed = orderService.confirm("uuid");

        assertEquals(OrderStatus.CONFIRMED, confirmed.getStatus());
    }

    @Test
    void confirmRejectsNonPendingOrder() {
        Order order = order("uuid");
        order.confirm();
        when(orderRepository.findByPublicId("uuid")).thenReturn(Optional.of(order));

        assertThrows(InvalidOrderStateException.class, () -> orderService.confirm("uuid"));
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void cancelRestocksItemsAndCancelsOrder() {
        Product product = product(1L, "Camisa", "100.00", 10);
        Order order = order("uuid");
        order.addItem(product, 2);
        order.recalculateTotals();
        when(orderRepository.findByPublicId("uuid")).thenReturn(Optional.of(order));
        when(orderRepository.save(order)).thenReturn(order);

        Order cancelled = orderService.cancel("uuid");

        assertEquals(OrderStatus.CANCELLED, cancelled.getStatus());
        verify(inventoryService).increaseStock(product, 2);
    }

    @Test
    void cancelRejectsAlreadyCancelledOrder() {
        Order order = order("uuid");
        order.cancel();
        when(orderRepository.findByPublicId("uuid")).thenReturn(Optional.of(order));

        assertThrows(InvalidOrderStateException.class, () -> orderService.cancel("uuid"));
        verify(inventoryService, never()).increaseStock(any(Product.class), anyInt());
    }

    @Test
    void getByPublicIdThrowsWhenNotFound() {
        when(orderRepository.findByPublicId("missing")).thenReturn(Optional.empty());

        assertThrows(OrderNotFoundException.class, () -> orderService.getByPublicId("missing"));
    }

    @Test
    void getByEmailReturnsPage() {
        Page<Order> page = new PageImpl<>(List.of(order("uuid")));
        when(orderRepository.findByCustomerEmailIgnoreCase(eq("a@b.com"), any(Pageable.class)))
                .thenReturn(page);

        assertSame(page, orderService.getByEmail("a@b.com", 0, 20));
    }

    @Test
    void getByEmailRejectsInvalidPagination() {
        assertThrows(IllegalArgumentException.class, () -> orderService.getByEmail("a@b.com", -1, 20));
        assertThrows(IllegalArgumentException.class, () -> orderService.getByEmail("a@b.com", 0, 101));
    }

    private Order order(String publicId) {
        return new Order(publicId, "token", "a@b.com", null);
    }

    private Product product(Long id, String name, String price, int stock) {
        Product product = new Product(name, "desc", new BigDecimal(price), null, null, null, stock, null);
        ReflectionTestUtils.setField(product, "id", id);
        return product;
    }
}
