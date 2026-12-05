package com.talentotech.backend_java.controller;

import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.talentotech.backend_java.config.CurrentUser;
import com.talentotech.backend_java.dto.CreateShipmentRequest;
import com.talentotech.backend_java.dto.ShipmentResponse;
import com.talentotech.backend_java.model.Shipment;
import com.talentotech.backend_java.model.User;
import com.talentotech.backend_java.service.ShipmentService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api")
@Validated
public class ShipmentController {

    private final ShipmentService shipmentService;

    public ShipmentController(ShipmentService shipmentService) {
        this.shipmentService = shipmentService;
    }

    @PostMapping("/orders/{orderPublicId}/shipments")
    public ResponseEntity<ShipmentResponse> createShipment(
            @PathVariable String orderPublicId,
            @Valid @RequestBody CreateShipmentRequest request,
            @CurrentUser User user) {
        Shipment shipment = shipmentService.create(orderPublicId, request, user);
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/shipments/{publicId}")
                .buildAndExpand(shipment.getPublicId())
                .toUri();
        return ResponseEntity.created(location).body(ShipmentResponse.from(shipment));
    }

    @GetMapping("/orders/{orderPublicId}/shipments")
    public ShipmentResponse getShipment(@PathVariable String orderPublicId, @CurrentUser User user) {
        return ShipmentResponse.from(shipmentService.getByOrder(orderPublicId, user));
    }

    @PatchMapping("/shipments/{publicId}/ship")
    public ShipmentResponse ship(
            @PathVariable String publicId,
            @RequestParam(required = false) String trackingNumber,
            @CurrentUser User user) {
        return ShipmentResponse.from(shipmentService.ship(publicId, trackingNumber, user));
    }

    @PatchMapping("/shipments/{publicId}/deliver")
    public ShipmentResponse deliver(@PathVariable String publicId, @CurrentUser User user) {
        return ShipmentResponse.from(shipmentService.deliver(publicId, user));
    }

    @PatchMapping("/shipments/{publicId}/cancel")
    public ShipmentResponse cancel(@PathVariable String publicId, @CurrentUser User user) {
        return ShipmentResponse.from(shipmentService.cancel(publicId, user));
    }
}
