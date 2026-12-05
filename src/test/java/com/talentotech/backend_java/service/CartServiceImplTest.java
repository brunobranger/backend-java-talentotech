package com.talentotech.backend_java.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.talentotech.backend_java.exception.CartNotFoundException;
import com.talentotech.backend_java.exception.InsufficientStockException;
import com.talentotech.backend_java.exception.InvalidCartStateException;
import com.talentotech.backend_java.model.Cart;
import com.talentotech.backend_java.model.CartStatus;
import com.talentotech.backend_java.model.Product;
import com.talentotech.backend_java.model.Role;
import com.talentotech.backend_java.model.User;
import com.talentotech.backend_java.repository.CartRepository;

@ExtendWith(MockitoExtension.class)
class CartServiceImplTest {

    @Mock
    private CartRepository cartRepository;

    @Mock
    private ProductService productService;

    @Mock
    private InventoryService inventoryService;

    @InjectMocks
    private CartServiceImpl cartService;

    @Test
    void createCartReturnsActiveCartWithToken() {
        when(cartRepository.save(any(Cart.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Cart cart = cartService.createCart();

        assertNotNull(cart.getToken());
        assertEquals(CartStatus.ACTIVE, cart.getStatus());
        assertTrue(cart.isEmpty());
    }

    @Test
    void getCartReturnsCart() {
        Cart cart = new Cart("token");
        when(cartRepository.findWithItemsByToken("token")).thenReturn(Optional.of(cart));

        assertSame(cart, cartService.getCart("token"));
    }

    @Test
    void getCartThrowsWhenNotFound() {
        when(cartRepository.findWithItemsByToken("missing")).thenReturn(Optional.empty());

        assertThrows(CartNotFoundException.class, () -> cartService.getCart("missing"));
    }

    @Test
    void addItemAddsProductToCart() {
        Cart cart = new Cart("token");
        Product product = product(1L, "Camisa", "100.00", 10);
        when(productService.getProductById(1L)).thenReturn(product);
        when(inventoryService.hasStock(product, 2)).thenReturn(true);
        when(cartRepository.save(cart)).thenReturn(cart);

        Cart result = cartService.addItem(cart, 1L, 2);

        assertEquals(1, result.getItems().size());
        assertEquals(2, result.getItems().get(0).getQuantity());
        assertEquals(new BigDecimal("200.00"), result.calculateSubtotal());
    }

    @Test
    void addItemMergesExistingProduct() {
        Cart cart = new Cart("token");
        Product product = product(1L, "Camisa", "100.00", 10);
        cart.addItem(product, 1);
        when(productService.getProductById(1L)).thenReturn(product);
        when(inventoryService.hasStock(product, 3)).thenReturn(true);
        when(cartRepository.save(cart)).thenReturn(cart);

        Cart result = cartService.addItem(cart, 1L, 2);

        assertEquals(1, result.getItems().size());
        assertEquals(3, result.getItems().get(0).getQuantity());
    }

    @Test
    void addItemRejectsInsufficientStock() {
        Cart cart = new Cart("token");
        Product product = product(1L, "Camisa", "100.00", 1);
        when(productService.getProductById(1L)).thenReturn(product);
        when(inventoryService.hasStock(product, 2)).thenReturn(false);

        assertThrows(InsufficientStockException.class, () -> cartService.addItem(cart, 1L, 2));
        verify(cartRepository, never()).save(any(Cart.class));
        assertTrue(cart.isEmpty());
    }

    @Test
    void updateItemChangesQuantity() {
        Cart cart = new Cart("token");
        Product product = product(1L, "Camisa", "100.00", 10);
        cart.addItem(product, 2);
        Long itemId = 10L;
        ReflectionTestUtils.setField(cart.getItems().get(0), "id", itemId);
        when(inventoryService.hasStock(product, 5)).thenReturn(true);
        when(cartRepository.save(cart)).thenReturn(cart);

        Cart result = cartService.updateItem(cart, itemId, 5);

        assertEquals(5, result.getItems().get(0).getQuantity());
    }

    @Test
    void updateItemRejectsInsufficientStock() {
        Cart cart = new Cart("token");
        Product product = product(1L, "Camisa", "100.00", 3);
        cart.addItem(product, 2);
        Long itemId = 10L;
        ReflectionTestUtils.setField(cart.getItems().get(0), "id", itemId);
        when(inventoryService.hasStock(product, 4)).thenReturn(false);

        assertThrows(InsufficientStockException.class, () -> cartService.updateItem(cart, itemId, 4));
        verify(cartRepository, never()).save(any(Cart.class));
    }

    @Test
    void removeItemDeletesItemFromCart() {
        Cart cart = new Cart("token");
        Product product = product(1L, "Camisa", "100.00", 10);
        cart.addItem(product, 2);
        Long itemId = 10L;
        ReflectionTestUtils.setField(cart.getItems().get(0), "id", itemId);
        when(cartRepository.save(cart)).thenReturn(cart);

        Cart result = cartService.removeItem(cart, itemId);

        assertTrue(result.isEmpty());
    }

    @Test
    void clearRemovesAllItems() {
        Cart cart = new Cart("token");
        cart.addItem(product(1L, "Camisa", "100.00", 10), 1);
        cart.addItem(product(2L, "Pantalón", "200.00", 10), 2);
        when(cartRepository.save(cart)).thenReturn(cart);

        Cart result = cartService.clear(cart);

        assertTrue(result.isEmpty());
    }

    @Test
    void getOrCreateForUserCreatesCartWhenMissing() {
        User user = user(1L);
        when(cartRepository.findByUserIdAndStatus(1L, CartStatus.ACTIVE)).thenReturn(Optional.empty());
        when(cartRepository.save(any(Cart.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Cart cart = cartService.getOrCreateForUser(user);

        assertEquals(CartStatus.ACTIVE, cart.getStatus());
        assertSame(user, cart.getUser());
        assertNotNull(cart.getToken());
    }

    @Test
    void getOrCreateForUserReturnsExistingActiveCart() {
        User user = user(1L);
        Cart existing = new Cart("user-token", user);
        when(cartRepository.findByUserIdAndStatus(1L, CartStatus.ACTIVE)).thenReturn(Optional.of(existing));

        assertSame(existing, cartService.getOrCreateForUser(user));
    }

    @Test
    void mergeGuestCartAddsItemsAndMarksGuestCartMerged() {
        User user = user(1L);
        Product product = product(1L, "Camisa", "100.00", 10);
        Cart userCart = new Cart("user-token", user);
        userCart.addItem(product, 1);
        Cart guestCart = new Cart("guest-token");
        guestCart.addItem(product, 2);

        when(cartRepository.findByUserIdAndStatus(1L, CartStatus.ACTIVE)).thenReturn(Optional.of(userCart));
        when(cartRepository.findWithItemsByToken("guest-token")).thenReturn(Optional.of(guestCart));
        when(cartRepository.save(any(Cart.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Cart merged = cartService.mergeGuestCart(user, "guest-token");

        assertEquals(3, merged.getItems().get(0).getQuantity());
        assertEquals(CartStatus.MERGED, guestCart.getStatus());
    }

    @Test
    void mergeGuestCartLimitsQuantityToAvailableStock() {
        User user = user(1L);
        Product product = product(1L, "Camisa", "100.00", 3);
        Cart userCart = new Cart("user-token", user);
        Cart guestCart = new Cart("guest-token");
        guestCart.addItem(product, 5);

        when(cartRepository.findByUserIdAndStatus(1L, CartStatus.ACTIVE)).thenReturn(Optional.of(userCart));
        when(cartRepository.findWithItemsByToken("guest-token")).thenReturn(Optional.of(guestCart));
        when(cartRepository.save(any(Cart.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Cart merged = cartService.mergeGuestCart(user, "guest-token");

        assertEquals(3, merged.getItems().get(0).getQuantity());
        assertEquals(CartStatus.MERGED, guestCart.getStatus());
    }

    @Test
    void mergeGuestCartIgnoresCheckedOutGuestCart() {
        User user = user(1L);
        Product product = product(1L, "Camisa", "100.00", 10);
        Cart userCart = new Cart("user-token", user);
        Cart guestCart = new Cart("guest-token");
        guestCart.addItem(product, 2);
        guestCart.markCheckedOut();

        when(cartRepository.findByUserIdAndStatus(1L, CartStatus.ACTIVE)).thenReturn(Optional.of(userCart));
        when(cartRepository.findWithItemsByToken("guest-token")).thenReturn(Optional.of(guestCart));

        Cart merged = cartService.mergeGuestCart(user, "guest-token");

        assertTrue(merged.isEmpty());
        assertEquals(CartStatus.CHECKED_OUT, guestCart.getStatus());
    }

    @Test
    void getActiveCartForUpdateReturnsActiveCart() {
        Cart cart = new Cart("token");
        when(cartRepository.findWithItemsByTokenForUpdate("token")).thenReturn(Optional.of(cart));

        assertSame(cart, cartService.getActiveCartForUpdate("token"));
    }

    @Test
    void getActiveCartForUpdateRejectsCheckedOutCart() {
        Cart cart = new Cart("token");
        cart.markCheckedOut();
        when(cartRepository.findWithItemsByTokenForUpdate("token")).thenReturn(Optional.of(cart));

        assertThrows(InvalidCartStateException.class, () -> cartService.getActiveCartForUpdate("token"));
        assertFalse(cart.getStatus() == CartStatus.ACTIVE);
    }

    @Test
    void getActiveCartForUpdateThrowsWhenNotFound() {
        when(cartRepository.findWithItemsByTokenForUpdate("missing")).thenReturn(Optional.empty());

        assertThrows(CartNotFoundException.class, () -> cartService.getActiveCartForUpdate("missing"));
    }

    private Product product(Long id, String name, String price, int stock) {
        Product product = new Product(name, "desc", new BigDecimal(price), null, null, null, stock, null);
        ReflectionTestUtils.setField(product, "id", id);
        return product;
    }

    private User user(Long id) {
        User user = new User("user" + id + "@test.com", "hash", Role.CUSTOMER);
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }
}
