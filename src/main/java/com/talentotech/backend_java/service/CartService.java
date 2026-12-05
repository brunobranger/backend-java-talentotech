package com.talentotech.backend_java.service;

import com.talentotech.backend_java.model.Cart;
import com.talentotech.backend_java.model.User;

public interface CartService {
    Cart createCart();

    Cart createCart(User user);

    Cart getCart(String token);

    Cart getOrCreateForUser(User user);

    Cart mergeGuestCart(User user, String guestToken);

    Cart addItem(Cart cart, Long productId, int quantity);

    Cart updateItem(Cart cart, Long itemId, int quantity);

    Cart removeItem(Cart cart, Long itemId);

    Cart clear(Cart cart);

    Cart getActiveCartForUpdate(String token);
}
