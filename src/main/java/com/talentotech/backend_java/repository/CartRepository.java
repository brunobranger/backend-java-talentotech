package com.talentotech.backend_java.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.talentotech.backend_java.model.Cart;
import com.talentotech.backend_java.model.CartStatus;

import jakarta.persistence.LockModeType;

@Repository
public interface CartRepository extends JpaRepository<Cart, Long> {

    @EntityGraph(attributePaths = { "items", "items.product" })
    @Query("select c from Cart c where c.token = :token")
    Optional<Cart> findWithItemsByToken(@Param("token") String token);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @EntityGraph(attributePaths = { "items", "items.product" })
    @Query("select c from Cart c where c.token = :token")
    Optional<Cart> findWithItemsByTokenForUpdate(@Param("token") String token);

    @EntityGraph(attributePaths = { "items", "items.product" })
    Optional<Cart> findByUserIdAndStatus(Long userId, CartStatus status);
}
