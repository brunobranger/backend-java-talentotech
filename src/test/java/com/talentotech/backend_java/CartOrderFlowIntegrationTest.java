package com.talentotech.backend_java;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.talentotech.backend_java.dto.CheckoutRequest;
import com.talentotech.backend_java.dto.CreateProductRequest;
import com.talentotech.backend_java.exception.InsufficientStockException;
import com.talentotech.backend_java.model.Cart;
import com.talentotech.backend_java.model.CartStatus;
import com.talentotech.backend_java.model.Order;
import com.talentotech.backend_java.model.OrderStatus;
import com.talentotech.backend_java.model.Product;
import com.talentotech.backend_java.service.CartService;
import com.talentotech.backend_java.service.OrderService;
import com.talentotech.backend_java.service.ProductService;

@SpringBootTest
class CartOrderFlowIntegrationTest {

    @Autowired
    private ProductService productService;

    @Autowired
    private CartService cartService;

    @Autowired
    private OrderService orderService;

    @Test
    void cartCheckoutAndCancelFlow() {
        Product product = productService.createProduct(new CreateProductRequest(
                "Camisa", "Algodón", new BigDecimal("100.00"), 10, null));

        Cart created = cartService.createCart();
        Cart loaded = cartService.getCart(created.getToken());
        Cart withItem = cartService.addItem(loaded, product.getId(), 2);

        assertEquals(1, withItem.getItems().size());
        assertEquals(new BigDecimal("200.00"), withItem.calculateSubtotal());

        Order order = orderService.checkout(created.getToken(), new CheckoutRequest("a@b.com", "nota"));

        assertEquals(OrderStatus.PENDING, order.getStatus());
        assertEquals(new BigDecimal("200.00"), order.getTotal());
        assertEquals(8, productService.getProductById(product.getId()).getStock());
        assertEquals(CartStatus.CHECKED_OUT, cartService.getCart(created.getToken()).getStatus());

        Order cancelled = orderService.cancel(order.getPublicId());

        assertEquals(OrderStatus.CANCELLED, cancelled.getStatus());
        assertEquals(10, productService.getProductById(product.getId()).getStock());
    }

    @Test
    void removingCartItemDeletesIt() {
        Product product = productService.createProduct(new CreateProductRequest(
                "Pantalón", "Jean", new BigDecimal("200.00"), 5, null));

        Cart cart = cartService.createCart();
        Cart withItem = cartService.addItem(cartService.getCart(cart.getToken()), product.getId(), 1);
        Long itemId = withItem.getItems().get(0).getId();

        Cart afterRemove = cartService.removeItem(withItem, itemId);

        assertTrue(afterRemove.isEmpty());
    }

    @Test
    void checkoutRollsBackWhenThereIsNoStock() {
        Product product = productService.createProduct(new CreateProductRequest(
                "Camisa", "Algodón", new BigDecimal("100.00"), 1, null));

        Cart cart = cartService.createCart();
        cartService.addItem(cartService.getCart(cart.getToken()), product.getId(), 1);
        productService.updateProduct(product.getId(), new BigDecimal("100.00"), 0);

        assertThrows(InsufficientStockException.class,
                () -> orderService.checkout(cart.getToken(), new CheckoutRequest("a@b.com", null)));

        assertEquals(CartStatus.ACTIVE, cartService.getCart(cart.getToken()).getStatus());
        assertEquals(0, productService.getProductById(product.getId()).getStock());
    }
}
