package com.talentotech.backend_java.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import com.talentotech.backend_java.exception.CartItemNotFoundException;
import com.talentotech.backend_java.exception.InvalidCartStateException;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

@Entity
@Table(name = "carts", uniqueConstraints = @UniqueConstraint(name = "uk_carts_token", columnNames = "token"))
public class Cart {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 36)
    private String token;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CartStatus status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @OneToMany(mappedBy = "cart", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CartItem> items = new ArrayList<>();

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    private LocalDateTime checkedOutAt;

    @Version
    private Long version;

    protected Cart() {
    }

    public Cart(String token) {
        this(token, null);
    }

    public Cart(String token, User user) {
        this.token = token;
        this.user = user;
        this.status = CartStatus.ACTIVE;
    }

    public void addItem(Product product, int quantity) {
        requireActive();
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }

        CartItem existing = findItemByProduct(product);
        if (existing != null) {
            existing.setQuantity(existing.getQuantity() + quantity);
            return;
        }
        items.add(new CartItem(this, product, quantity));
    }

    public void updateItem(Long itemId, int quantity) {
        requireActive();
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }
        findItem(itemId).setQuantity(quantity);
    }

    public void removeItem(Long itemId) {
        requireActive();
        items.remove(findItem(itemId));
    }

    public void clear() {
        requireActive();
        items.clear();
    }

    public CartItem findItem(Long itemId) {
        return items.stream()
                .filter(item -> Objects.equals(item.getId(), itemId))
                .findFirst()
                .orElseThrow(() -> new CartItemNotFoundException(itemId));
    }

    public CartItem findItemByProduct(Product product) {
        return items.stream()
                .filter(item -> Objects.equals(item.getProduct().getId(), product.getId()))
                .findFirst()
                .orElse(null);
    }

    public void requireActive() {
        if (status != CartStatus.ACTIVE) {
            throw new InvalidCartStateException("The cart is not active");
        }
    }

    public void markCheckedOut() {
        requireActive();
        this.status = CartStatus.CHECKED_OUT;
        this.checkedOutAt = LocalDateTime.now();
    }

    public void markMerged() {
        requireActive();
        this.status = CartStatus.MERGED;
    }

    public BigDecimal calculateSubtotal() {
        return items.stream()
                .map(CartItem::subtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    public Long getId() {
        return id;
    }

    public String getToken() {
        return token;
    }

    public CartStatus getStatus() {
        return status;
    }

    public User getUser() {
        return user;
    }

    public List<CartItem> getItems() {
        return items;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public LocalDateTime getCheckedOutAt() {
        return checkedOutAt;
    }

    public Long getVersion() {
        return version;
    }
}
