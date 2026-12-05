package com.talentotech.backend_java.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.test.util.ReflectionTestUtils;

import com.talentotech.backend_java.dto.CreateProductRequest;
import com.talentotech.backend_java.exception.ProductNotFoundException;
import com.talentotech.backend_java.model.Audience;
import com.talentotech.backend_java.model.Category;
import com.talentotech.backend_java.model.Product;
import com.talentotech.backend_java.repository.CategoryRepository;
import com.talentotech.backend_java.repository.ProductRepository;

@ExtendWith(MockitoExtension.class)
class ProductServiceImplTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private ProductServiceImpl productService;

    @Test
    void getProductsReturnsAllWithoutFiltersNorSort() {
        Page<Product> page = new PageImpl<>(List.of());
        Pageable pageable = PageRequest.of(0, 20, Sort.unsorted());
        when(productRepository.findCatalog(null, null, null, null, null, pageable)).thenReturn(page);

        assertSame(page, productService.getProducts(null, null, null, null, null, 0, 20));
        verify(productRepository).findCatalog(null, null, null, null, null, pageable);
    }

    @Test
    void getProductsSortsByPriceAscending() {
        Pageable pageable = PageRequest.of(0, 20, Sort.by("price").ascending());
        Page<Product> page = new PageImpl<>(List.of());
        when(productRepository.findCatalog(null, null, null, null, null, pageable)).thenReturn(page);

        assertSame(page, productService.getProducts(null, null, null, null, "price_asc", 0, 20));
        verify(productRepository).findCatalog(null, null, null, null, null, pageable);
    }

    @Test
    void getProductsSortsByPriceDescending() {
        Pageable pageable = PageRequest.of(0, 20, Sort.by("price").descending());
        Page<Product> page = new PageImpl<>(List.of());
        when(productRepository.findCatalog(null, null, null, null, null, pageable)).thenReturn(page);

        assertSame(page, productService.getProducts(null, null, null, null, "price_desc", 0, 20));
        verify(productRepository).findCatalog(null, null, null, null, null, pageable);
    }

    @Test
    void getProductsFiltersByMinPrice() {
        Pageable pageable = PageRequest.of(0, 20, Sort.by("price").ascending());
        Page<Product> page = new PageImpl<>(List.of());
        BigDecimal minPrice = new BigDecimal("100.00");
        when(productRepository.findCatalog(null, minPrice, null, null, null, pageable)).thenReturn(page);

        assertSame(page, productService.getProducts(minPrice, null, null, null, "price_asc", 0, 20));
        verify(productRepository).findCatalog(null, minPrice, null, null, null, pageable);
    }

    @Test
    void getProductsFiltersByMaxPrice() {
        Pageable pageable = PageRequest.of(0, 20, Sort.unsorted());
        Page<Product> page = new PageImpl<>(List.of());
        BigDecimal maxPrice = new BigDecimal("500.00");
        when(productRepository.findCatalog(null, null, maxPrice, null, null, pageable)).thenReturn(page);

        assertSame(page, productService.getProducts(null, maxPrice, null, null, null, 0, 20));
        verify(productRepository).findCatalog(null, null, maxPrice, null, null, pageable);
    }

    @Test
    void getProductsFiltersByPriceRange() {
        Pageable pageable = PageRequest.of(0, 20, Sort.by("price").ascending());
        Page<Product> page = new PageImpl<>(List.of());
        BigDecimal minPrice = new BigDecimal("100.00");
        BigDecimal maxPrice = new BigDecimal("500.00");
        when(productRepository.findCatalog(null, minPrice, maxPrice, null, null, pageable)).thenReturn(page);

        assertSame(page, productService.getProducts(minPrice, maxPrice, null, null, "price_asc", 0, 20));
        verify(productRepository).findCatalog(null, minPrice, maxPrice, null, null, pageable);
    }

    @Test
    void getProductsFiltersByCategoryAndAudience() {
        Pageable pageable = PageRequest.of(0, 20, Sort.unsorted());
        Page<Product> page = new PageImpl<>(List.of());
        when(productRepository.findCatalog(null, null, null, 7L, Audience.MUJER, pageable)).thenReturn(page);

        assertSame(page, productService.getProducts(null, null, 7L, Audience.MUJER, null, 0, 20));
        verify(productRepository).findCatalog(null, null, null, 7L, Audience.MUJER, pageable);
    }

    @Test
    void getProductsRejectsInvalidPriceRange() {
        assertThrows(IllegalArgumentException.class,
                () -> productService.getProducts(
                        new BigDecimal("500.00"), new BigDecimal("100.00"), null, null, null, 0, 20));
    }

    @Test
    void getProductsRejectsInvalidSort() {
        assertThrows(IllegalArgumentException.class,
                () -> productService.getProducts(null, null, null, null, "name_asc", 0, 20));
    }

    @Test
    void getProductsRejectsInvalidPagination() {
        assertThrows(IllegalArgumentException.class,
                () -> productService.getProducts(null, null, null, null, null, -1, 20));
        assertThrows(IllegalArgumentException.class,
                () -> productService.getProducts(null, null, null, null, null, 0, 101));
    }

    @Test
    void getProductByIdThrowsWhenNotFound() {
        when(productRepository.findByIdWithDetails(1L)).thenReturn(Optional.empty());

        assertThrows(ProductNotFoundException.class, () -> productService.getProductById(1L));
    }

    @Test
    void searchProductsDelegatesToRepository() {
        Pageable pageable = PageRequest.of(0, 20, Sort.unsorted());
        Page<Product> page = new PageImpl<>(List.of());
        when(productRepository.findCatalog("cami", null, null, null, null, pageable)).thenReturn(page);

        assertSame(page, productService.searchProducts("cami", null, null, 0, 20));
    }

    @Test
    void searchProductsFiltersByCategoryAndAudience() {
        Pageable pageable = PageRequest.of(0, 20, Sort.unsorted());
        Page<Product> page = new PageImpl<>(List.of());
        when(productRepository.findCatalog("cami", null, null, 7L, Audience.HOMBRE, pageable)).thenReturn(page);

        assertSame(page, productService.searchProducts("cami", 7L, Audience.HOMBRE, 0, 20));
        verify(productRepository).findCatalog("cami", null, null, 7L, Audience.HOMBRE, pageable);
    }

    @Test
    void createProductResolvesCategoryAndSaves() {
        Category category = new Category(1L, "Camisas", null);
        CreateProductRequest request = new CreateProductRequest(
                "Camisa", "Algodón", new BigDecimal("15000.00"), 10, 1L);
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Product product = productService.createProduct(request);

        assertEquals("Camisa", product.getName());
        assertEquals(new BigDecimal("15000.00"), product.getPrice());
        assertEquals(10, product.getStock());
        assertEquals(category, product.getCategory());
        verify(productRepository).save(any(Product.class));
    }

    @Test
    void createProductWithoutCategorySaves() {
        CreateProductRequest request = new CreateProductRequest(
                "Camisa", "Algodón", new BigDecimal("15000.00"), 10, null);
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Product product = productService.createProduct(request);

        assertNull(product.getCategory());
        verify(productRepository).save(any(Product.class));
    }

    @Test
    void createProductRejectsUnknownCategory() {
        CreateProductRequest request = new CreateProductRequest(
                "Camisa", "Algodón", new BigDecimal("15000.00"), 10, 99L);
        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> productService.createProduct(request));
        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void updateProductChangesPriceAndStock() {
        Product product = product(1L, "Camisa", "15000.00", 10);
        when(productRepository.findByIdWithDetails(1L)).thenReturn(Optional.of(product));
        when(productRepository.save(product)).thenReturn(product);

        Product updated = productService.updateProduct(1L, new BigDecimal("18000.00"), 8);

        assertEquals(new BigDecimal("18000.00"), updated.getPrice());
        assertEquals(8, updated.getStock());
    }

    @Test
    void updateProductRejectsInvalidValues() {
        assertThrows(IllegalArgumentException.class,
                () -> productService.updateProduct(1L, BigDecimal.ZERO, 8));
        assertThrows(IllegalArgumentException.class,
                () -> productService.updateProduct(1L, new BigDecimal("100.00"), -1));
    }

    @Test
    void deleteProductDeletesExistingProduct() {
        Product product = product(1L, "Camisa", "15000.00", 10);
        when(productRepository.findByIdWithDetails(1L)).thenReturn(Optional.of(product));

        productService.deleteProduct(1L);

        verify(productRepository).delete(product);
    }

    private Product product(Long id, String name, String price, int stock) {
        Product product = new Product(name, "desc", new BigDecimal(price), null, null, null, stock, null);
        ReflectionTestUtils.setField(product, "id", id);
        return product;
    }
}
