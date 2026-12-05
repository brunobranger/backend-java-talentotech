package com.talentotech.backend_java.service;

import com.talentotech.backend_java.dto.CreateShipmentRequest;
import com.talentotech.backend_java.model.Shipment;
import com.talentotech.backend_java.model.User;

public interface ShipmentService {

    Shipment create(String orderPublicId, CreateShipmentRequest request, User actor);

    Shipment getByOrder(String orderPublicId, User actor);

    Shipment ship(String publicId, String trackingNumber, User actor);

    Shipment deliver(String publicId, User actor);

    Shipment cancel(String publicId, User actor);
}
