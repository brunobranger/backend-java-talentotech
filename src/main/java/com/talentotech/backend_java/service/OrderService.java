package com.talentotech.backend_java.service;

import org.springframework.data.domain.Page;

import com.talentotech.backend_java.dto.CheckoutRequest;
import com.talentotech.backend_java.model.Order;
import com.talentotech.backend_java.model.User;

public interface OrderService {
    Order checkout(String cartToken, CheckoutRequest request);

    Order checkout(String cartToken, CheckoutRequest request, User user);

    Order getByPublicId(String publicId);

    Page<Order> getByEmail(String email, int page, int size);

    Page<Order> getByUser(User user, int page, int size);

    Order confirm(String publicId);

    Order confirm(String publicId, User actor);

    Order cancel(String publicId);

    Order cancel(String publicId, User actor);
}
