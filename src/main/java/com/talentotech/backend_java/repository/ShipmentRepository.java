package com.talentotech.backend_java.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.talentotech.backend_java.model.Shipment;

@Repository
public interface ShipmentRepository extends JpaRepository<Shipment, Long> {

    @EntityGraph(attributePaths = "order")
    Optional<Shipment> findByPublicId(String publicId);

    @EntityGraph(attributePaths = "order")
    Optional<Shipment> findByOrderId(Long orderId);

    boolean existsByOrderId(Long orderId);
}
