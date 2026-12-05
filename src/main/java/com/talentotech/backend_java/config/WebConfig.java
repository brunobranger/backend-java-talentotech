package com.talentotech.backend_java.config;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final CartArgumentResolver cartArgumentResolver;
    private final CurrentUserArgumentResolver currentUserArgumentResolver;
    private final String mediaDir;

    public WebConfig(CartArgumentResolver cartArgumentResolver,
            CurrentUserArgumentResolver currentUserArgumentResolver,
            @Value("${app.media.dir:media}") String mediaDir) {
        this.cartArgumentResolver = cartArgumentResolver;
        this.currentUserArgumentResolver = currentUserArgumentResolver;
        this.mediaDir = mediaDir;
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(currentUserArgumentResolver);
        resolvers.add(cartArgumentResolver);
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path productsDir = Paths.get(mediaDir, "products").toAbsolutePath().normalize();
        String location = productsDir.toUri().toString();
        if (!location.endsWith("/")) {
            location += "/";
        }
        registry.addResourceHandler("/images/products/**")
                .addResourceLocations(location);
    }
}
