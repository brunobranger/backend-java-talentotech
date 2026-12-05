package com.talentotech.backend_java.service;

import java.math.BigDecimal;

import com.talentotech.backend_java.dto.CreateProductRequest;
import com.talentotech.backend_java.model.Category;
import com.talentotech.backend_java.model.Product;
import com.talentotech.backend_java.repository.CategoryRepository;
import com.talentotech.backend_java.repository.ProductRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.talentotech.backend_java.exception.ProductNotFoundException;

@Service
public class ProductServiceImpl implements ProductService {
    private static final int MAX_PAGE_SIZE = 100;

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    public ProductServiceImpl(ProductRepository productRepository, CategoryRepository categoryRepository) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
    }

    @Override
    @Transactional
    public Product createProduct(CreateProductRequest request) {
        Category category = null;
        if (request.categoryId() != null) {
            category = categoryRepository.findById(request.categoryId())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Category with id " + request.categoryId() + " not found"));
        }

        Product product = new Product(
                request.name(),
                request.description(),
                request.price(),
                category,
                null,
                null,
                request.stock(),
                null);
        product.setAudience(request.audience());
        return productRepository.save(product);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Product> getProducts(BigDecimal minPrice, BigDecimal maxPrice, String sort, int page, int size) {
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new IllegalArgumentException("minPrice cannot be greater than maxPrice");
        }

        Pageable pageable = pageable(page, size, sortOrder(sort));

        if (minPrice != null && maxPrice != null) {
            return productRepository.findByPriceBetween(minPrice, maxPrice, pageable);
        }
        if (minPrice != null) {
            return productRepository.findByPriceGreaterThanEqual(minPrice, pageable);
        }
        if (maxPrice != null) {
            return productRepository.findByPriceLessThanEqual(maxPrice, pageable);
        }
        return productRepository.findAllWithDetails(pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Product> searchProducts(String text, int page, int size) {
        return productRepository.findByNameContainingIgnoreCase(text, pageable(page, size, Sort.unsorted()));
    }

    @Override
    @Transactional(readOnly = true)
    public Product getProductByName(String name) {
        return productRepository.findByNameWithDetails(name)
                .orElseThrow(() -> new ProductNotFoundException(name));
    }

    @Override
    @Transactional(readOnly = true)
    public Product getProductById(Long productId) {
        return productRepository.findByIdWithDetails(productId)
                .orElseThrow(() -> new ProductNotFoundException(productId));
    }

    @Override
    @Transactional
    public Product updateProduct(Long productId, BigDecimal price, int stock) {
        if (price == null || price.signum() <= 0) {
            throw new IllegalArgumentException("Price must be positive");
        }
        if (stock < 0) {
            throw new IllegalArgumentException("Stock cannot be negative");
        }

        Product product = getProductById(productId);
        product.setPrice(price);
        product.setStock(stock);
        return productRepository.save(product);
    }

    @Override
    @Transactional
    public void deleteProduct(Long id) {
        Product product = getProductById(id);
        productRepository.delete(product);
    }

    private Pageable pageable(int page, int size, Sort sort) {
        if (page < 0) {
            throw new IllegalArgumentException("Page must be zero or positive");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("Size must be between 1 and " + MAX_PAGE_SIZE);
        }
        return PageRequest.of(page, size, sort);
    }

    private Sort sortOrder(String sort) {
        if (sort == null || sort.isBlank()) {
            return Sort.unsorted();
        }
        if ("price_asc".equalsIgnoreCase(sort)) {
            return Sort.by("price").ascending();
        }
        if ("price_desc".equalsIgnoreCase(sort)) {
            return Sort.by("price").descending();
        }
        throw new IllegalArgumentException("sort must be price_asc or price_desc");
    }
}
