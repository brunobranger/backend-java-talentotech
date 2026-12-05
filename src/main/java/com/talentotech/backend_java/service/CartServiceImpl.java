package com.talentotech.backend_java.service;

import java.util.Objects;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.talentotech.backend_java.exception.CartNotFoundException;
import com.talentotech.backend_java.exception.InsufficientStockException;
import com.talentotech.backend_java.model.Cart;
import com.talentotech.backend_java.model.CartItem;
import com.talentotech.backend_java.model.CartStatus;
import com.talentotech.backend_java.model.Product;
import com.talentotech.backend_java.model.User;
import com.talentotech.backend_java.repository.CartRepository;

@Service
public class CartServiceImpl implements CartService {

    private final CartRepository cartRepository;
    private final ProductService productService;
    private final InventoryService inventoryService;

    public CartServiceImpl(CartRepository cartRepository, ProductService productService,
            InventoryService inventoryService) {
        this.cartRepository = cartRepository;
        this.productService = productService;
        this.inventoryService = inventoryService;
    }

    @Override
    @Transactional
    public Cart createCart() {
        return createCart(null);
    }

    @Override
    @Transactional
    public Cart createCart(User user) {
        return cartRepository.save(new Cart(UUID.randomUUID().toString(), user));
    }

    @Override
    @Transactional(readOnly = true)
    public Cart getCart(String token) {
        return cartRepository.findWithItemsByToken(token)
                .orElseThrow(() -> new CartNotFoundException(token));
    }

    @Override
    @Transactional
    public Cart getOrCreateForUser(User user) {
        return cartRepository.findByUserIdAndStatus(user.getId(), CartStatus.ACTIVE)
                .orElseGet(() -> cartRepository.save(new Cart(UUID.randomUUID().toString(), user)));
    }

    @Override
    @Transactional
    public Cart mergeGuestCart(User user, String guestToken) {
        Cart userCart = getOrCreateForUser(user);
        if (guestToken == null || guestToken.isBlank()) {
            return userCart;
        }

        Cart guestCart = cartRepository.findWithItemsByToken(guestToken).orElse(null);
        if (guestCart == null
                || guestCart.getStatus() != CartStatus.ACTIVE
                || Objects.equals(guestCart.getToken(), userCart.getToken())) {
            return userCart;
        }

        for (CartItem guestItem : guestCart.getItems()) {
            int available = guestItem.getProduct().getStock();
            if (available <= 0) {
                continue;
            }
            CartItem existing = userCart.findItemByProduct(guestItem.getProduct());
            int alreadyInCart = existing != null ? existing.getQuantity() : 0;
            int quantityToAdd = Math.min(guestItem.getQuantity(), Math.max(0, available - alreadyInCart));
            if (quantityToAdd > 0) {
                userCart.addItem(guestItem.getProduct(), quantityToAdd);
            }
        }

        guestCart.markMerged();
        cartRepository.save(guestCart);
        return cartRepository.save(userCart);
    }

    @Override
    @Transactional
    public Cart addItem(Cart cart, Long productId, int quantity) {
        cart.requireActive();
        Product product = productService.getProductById(productId);

        CartItem existing = cart.findItemByProduct(product);
        int totalQuantity = quantity + (existing != null ? existing.getQuantity() : 0);
        if (!inventoryService.hasStock(product, totalQuantity)) {
            throw new InsufficientStockException(product.getName(), totalQuantity);
        }

        cart.addItem(product, quantity);
        return cartRepository.save(cart);
    }

    @Override
    @Transactional
    public Cart updateItem(Cart cart, Long itemId, int quantity) {
        cart.requireActive();
        CartItem item = cart.findItem(itemId);
        if (!inventoryService.hasStock(item.getProduct(), quantity)) {
            throw new InsufficientStockException(item.getProduct().getName(), quantity);
        }

        cart.updateItem(itemId, quantity);
        return cartRepository.save(cart);
    }

    @Override
    @Transactional
    public Cart removeItem(Cart cart, Long itemId) {
        cart.removeItem(itemId);
        return cartRepository.save(cart);
    }

    @Override
    @Transactional
    public Cart clear(Cart cart) {
        cart.clear();
        return cartRepository.save(cart);
    }

    @Override
    @Transactional
    public Cart getActiveCartForUpdate(String token) {
        Cart cart = cartRepository.findWithItemsByTokenForUpdate(token)
                .orElseThrow(() -> new CartNotFoundException(token));
        cart.requireActive();
        return cart;
    }
}
