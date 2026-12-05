package com.talentotech.backend_java.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.talentotech.backend_java.exception.InsufficientStockException;
import com.talentotech.backend_java.model.Product;
import com.talentotech.backend_java.repository.ProductRepository;

@Service
public class InventoryServiceImpl implements InventoryService {

    private final ProductRepository productRepository;

    public InventoryServiceImpl(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Override
    public boolean hasStock(Product product, int quantity) {
        return quantity > 0 && product.getStock() >= quantity;
    }

    @Override
    @Transactional
    public void decreaseStock(Product product, int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }
        int updated = productRepository.decreaseStock(product.getId(), quantity);
        if (updated == 0) {
            throw new InsufficientStockException(product.getName(), quantity);
        }
    }

    @Override
    @Transactional
    public void increaseStock(Product product, int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }
        productRepository.increaseStock(product.getId(), quantity);
    }
}
