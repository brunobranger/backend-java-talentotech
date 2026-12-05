package com.talentotech.backend_java.dto;

import java.time.LocalDateTime;

import com.talentotech.backend_java.model.Shipment;

public record ShipmentResponse(
        String publicId,
        String orderPublicId,
        String carrier,
        String trackingNumber,
        String status,
        AddressResponse address,
        LocalDateTime shippedAt,
        LocalDateTime deliveredAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public static ShipmentResponse from(Shipment shipment) {
        return new ShipmentResponse(
                shipment.getPublicId(),
                shipment.getOrder().getPublicId(),
                shipment.getCarrier(),
                shipment.getTrackingNumber(),
                shipment.getStatus().name(),
                AddressResponse.from(shipment.getAddress()),
                shipment.getShippedAt(),
                shipment.getDeliveredAt(),
                shipment.getCreatedAt(),
                shipment.getUpdatedAt());
    }
}
