package com.talentotech.backend_java.config;

import java.util.Optional;

import org.springframework.core.MethodParameter;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import com.talentotech.backend_java.model.Cart;
import com.talentotech.backend_java.model.User;
import com.talentotech.backend_java.security.CurrentUserProvider;
import com.talentotech.backend_java.service.CartService;

@Component
public class CartArgumentResolver implements HandlerMethodArgumentResolver {

    public static final String CART_TOKEN_HEADER = "X-Cart-Token";

    private final CartService cartService;
    private final CurrentUserProvider currentUserProvider;

    public CartArgumentResolver(CartService cartService, CurrentUserProvider currentUserProvider) {
        this.cartService = cartService;
        this.currentUserProvider = currentUserProvider;
    }

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(CurrentCart.class)
                && Cart.class.isAssignableFrom(parameter.getParameterType());
    }

    @Override
    public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
            NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
        Optional<User> currentUser = currentUserProvider.getCurrentUser();
        if (currentUser.isPresent()) {
            return cartService.getOrCreateForUser(currentUser.get());
        }

        String token = webRequest.getHeader(CART_TOKEN_HEADER);
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException(CART_TOKEN_HEADER + " header is required");
        }
        return cartService.getCart(token);
    }
}
