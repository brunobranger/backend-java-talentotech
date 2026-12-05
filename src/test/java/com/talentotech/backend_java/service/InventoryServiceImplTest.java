package com.talentotech.backend_java.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.talentotech.backend_java.exception.InsufficientStockException;
import com.talentotech.backend_java.model.Product;
import com.talentotech.backend_java.repository.ProductRepository;

@ExtendWith(MockitoExtension.class)
class InventoryServiceImplTest {

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private InventoryServiceImpl inventoryService;

    @Test
    void hasStockReturnsTrueWhenEnoughStock() {
        assertTrue(inventoryService.hasStock(product(1L, "Camisa", 10), 10));
    }

    @Test
    void hasStockReturnsFalseWhenNotEnoughStock() {
        assertFalse(inventoryService.hasStock(product(1L, "Camisa", 1), 2));
    }

    @Test
    void hasStockReturnsFalseForNonPositiveQuantity() {
        assertFalse(inventoryService.hasStock(product(1L, "Camisa", 10), 0));
    }

    @Test
    void decreaseStockUpdatesRepository() {
        when(productRepository.decreaseStock(1L, 2)).thenReturn(1);

        inventoryService.decreaseStock(product(1L, "Camisa", 10), 2);

        verify(productRepository).decreaseStock(1L, 2);
    }

    @Test
    void decreaseStockThrowsWhenThereIsNoStock() {
        when(productRepository.decreaseStock(1L, 2)).thenReturn(0);

        assertThrows(InsufficientStockException.class,
                () -> inventoryService.decreaseStock(product(1L, "Camisa", 1), 2));
    }

    @Test
    void decreaseStockRejectsNonPositiveQuantity() {
        assertThrows(IllegalArgumentException.class,
                () -> inventoryService.decreaseStock(product(1L, "Camisa", 10), 0));
    }

    @Test
    void increaseStockUpdatesRepository() {
        inventoryService.increaseStock(product(1L, "Camisa", 10), 2);

        verify(productRepository).increaseStock(1L, 2);
    }

    @Test
    void increaseStockRejectsNonPositiveQuantity() {
        assertThrows(IllegalArgumentException.class,
                () -> inventoryService.increaseStock(product(1L, "Camisa", 10), 0));
    }

    private Product product(Long id, String name, int stock) {
        Product product = new Product(name, "desc", new BigDecimal("100.00"), null, null, null, stock, null);
        ReflectionTestUtils.setField(product, "id", id);
        return product;
    }
}
