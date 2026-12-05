package com.talentotech.backend_java.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.talentotech.backend_java.dto.CreateShipmentRequest;
import com.talentotech.backend_java.exception.InvalidShipmentStateException;
import com.talentotech.backend_java.exception.OrderNotFoundException;
import com.talentotech.backend_java.exception.ShipmentNotFoundException;
import com.talentotech.backend_java.model.Address;
import com.talentotech.backend_java.model.Order;
import com.talentotech.backend_java.model.OrderStatus;
import com.talentotech.backend_java.model.Shipment;
import com.talentotech.backend_java.model.User;
import com.talentotech.backend_java.repository.OrderRepository;
import com.talentotech.backend_java.repository.ShipmentRepository;

@Service
public class ShipmentServiceImpl implements ShipmentService {

    private final ShipmentRepository shipmentRepository;
    private final OrderRepository orderRepository;
    private final OrderAccessPolicy orderAccessPolicy;

    public ShipmentServiceImpl(ShipmentRepository shipmentRepository, OrderRepository orderRepository,
            OrderAccessPolicy orderAccessPolicy) {
        this.shipmentRepository = shipmentRepository;
        this.orderRepository = orderRepository;
        this.orderAccessPolicy = orderAccessPolicy;
    }

    @Override
    @Transactional
    public Shipment create(String orderPublicId, CreateShipmentRequest request, User actor) {
        Order order = getOrder(orderPublicId);
        orderAccessPolicy.assertCanManage(order, actor);

        if (order.getStatus() != OrderStatus.CONFIRMED) {
            throw new InvalidShipmentStateException("Only confirmed orders can be shipped");
        }
        if (shipmentRepository.existsByOrderId(order.getId())) {
            throw new InvalidShipmentStateException("The order already has a shipment");
        }

        Address address = request.address() != null ? request.address().toAddress() : order.getShippingAddress();
        Shipment shipment = new Shipment(order, request.carrier(), request.trackingNumber(), address);
        return shipmentRepository.save(shipment);
    }

    @Override
    @Transactional(readOnly = true)
    public Shipment getByOrder(String orderPublicId, User actor) {
        Order order = getOrder(orderPublicId);
        orderAccessPolicy.assertCanManage(order, actor);
        return shipmentRepository.findByOrderId(order.getId())
                .orElseThrow(() -> new ShipmentNotFoundException(orderPublicId));
    }

    @Override
    @Transactional
    public Shipment ship(String publicId, String trackingNumber, User actor) {
        Shipment shipment = getShipment(publicId);
        orderAccessPolicy.assertCanManage(shipment.getOrder(), actor);

        shipment.ship(trackingNumber);
        Order order = shipment.getOrder();
        order.markShipped();
        orderRepository.save(order);
        return shipmentRepository.save(shipment);
    }

    @Override
    @Transactional
    public Shipment deliver(String publicId, User actor) {
        Shipment shipment = getShipment(publicId);
        orderAccessPolicy.assertCanManage(shipment.getOrder(), actor);

        shipment.deliver();
        Order order = shipment.getOrder();
        order.markDelivered();
        orderRepository.save(order);
        return shipmentRepository.save(shipment);
    }

    @Override
    @Transactional
    public Shipment cancel(String publicId, User actor) {
        Shipment shipment = getShipment(publicId);
        orderAccessPolicy.assertCanManage(shipment.getOrder(), actor);
        shipment.cancel();
        return shipmentRepository.save(shipment);
    }

    private Order getOrder(String orderPublicId) {
        return orderRepository.findByPublicId(orderPublicId)
                .orElseThrow(() -> new OrderNotFoundException(orderPublicId));
    }

    private Shipment getShipment(String publicId) {
        return shipmentRepository.findByPublicId(publicId)
                .orElseThrow(() -> new ShipmentNotFoundException(publicId));
    }
}
