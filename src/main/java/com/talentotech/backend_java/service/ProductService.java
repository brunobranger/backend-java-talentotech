package com.talentotech.backend_java.service;

import java.math.BigDecimal;

import org.springframework.data.domain.Page;

import com.talentotech.backend_java.dto.CreateProductRequest;
import com.talentotech.backend_java.model.Product;

public interface ProductService {
    Product createProduct(CreateProductRequest request);
    Page<Product> getProducts(BigDecimal minPrice, BigDecimal maxPrice, String sort, int page, int size);
    Product getProductByName(String name);
    Page<Product> searchProducts(String text, int page, int size);
    Product getProductById(Long id);
    Product updateProduct(Long id, BigDecimal price, int stock);
    void deleteProduct(Long id);
}
