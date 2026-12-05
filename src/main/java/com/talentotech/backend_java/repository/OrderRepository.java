package com.talentotech.backend_java.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.talentotech.backend_java.model.Order;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    @EntityGraph(attributePaths = { "items", "items.product" })
    Optional<Order> findByPublicId(String publicId);

    @EntityGraph(attributePaths = { "items", "items.product" })
    Page<Order> findByCustomerEmailIgnoreCase(String email, Pageable pageable);

    @EntityGraph(attributePaths = { "items", "items.product" })
    Page<Order> findByUserId(Long userId, Pageable pageable);
}
