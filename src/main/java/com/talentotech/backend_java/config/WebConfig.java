package com.talentotech.backend_java.config;

import java.util.List;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final CartArgumentResolver cartArgumentResolver;
    private final CurrentUserArgumentResolver currentUserArgumentResolver;

    public WebConfig(CartArgumentResolver cartArgumentResolver,
            CurrentUserArgumentResolver currentUserArgumentResolver) {
        this.cartArgumentResolver = cartArgumentResolver;
        this.currentUserArgumentResolver = currentUserArgumentResolver;
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(currentUserArgumentResolver);
        resolvers.add(cartArgumentResolver);
    }
}
