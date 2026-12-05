package com.talentotech.backend_java.repository;

import com.talentotech.backend_java.model.Product;

import java.math.BigDecimal;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    @EntityGraph(attributePaths = { "category", "image" })
    @Query("select p from Product p where p.id = :id")
    Optional<Product> findByIdWithDetails(@Param("id") Long id);

    @EntityGraph(attributePaths = { "category", "image" })
    @Query("select p from Product p where p.name = :name")
    Optional<Product> findByNameWithDetails(@Param("name") String name);

    @EntityGraph(attributePaths = { "category", "image" })
    @Query("select p from Product p")
    Page<Product> findAllWithDetails(Pageable pageable);

    @EntityGraph(attributePaths = { "category", "image" })
    Page<Product> findByPriceGreaterThanEqual(BigDecimal price, Pageable pageable);

    @EntityGraph(attributePaths = { "category", "image" })
    Page<Product> findByPriceLessThanEqual(BigDecimal price, Pageable pageable);

    @EntityGraph(attributePaths = { "category", "image" })
    Page<Product> findByPriceBetween(BigDecimal min, BigDecimal max, Pageable pageable);

    @EntityGraph(attributePaths = { "category", "image" })
    Page<Product> findByNameContainingIgnoreCase(String text, Pageable pageable);

    @Modifying(flushAutomatically = true)
    @Query("""
            update Product p
               set p.stock = p.stock - :quantity
             where p.id = :productId
               and p.stock >= :quantity
            """)
    int decreaseStock(@Param("productId") Long productId, @Param("quantity") int quantity);

    @Modifying(flushAutomatically = true)
    @Query("""
            update Product p
               set p.stock = p.stock + :quantity
             where p.id = :productId
            """)
    int increaseStock(@Param("productId") Long productId, @Param("quantity") int quantity);
}
