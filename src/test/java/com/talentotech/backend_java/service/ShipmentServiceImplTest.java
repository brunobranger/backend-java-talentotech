package com.talentotech.backend_java.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.talentotech.backend_java.dto.AddressRequest;
import com.talentotech.backend_java.dto.CreateShipmentRequest;
import com.talentotech.backend_java.exception.InvalidShipmentStateException;
import com.talentotech.backend_java.exception.ShipmentNotFoundException;
import com.talentotech.backend_java.model.Address;
import com.talentotech.backend_java.model.Order;
import com.talentotech.backend_java.model.OrderStatus;
import com.talentotech.backend_java.model.Product;
import com.talentotech.backend_java.model.Shipment;
import com.talentotech.backend_java.model.ShipmentStatus;
import com.talentotech.backend_java.repository.OrderRepository;
import com.talentotech.backend_java.repository.ShipmentRepository;

@ExtendWith(MockitoExtension.class)
class ShipmentServiceImplTest {

    @Mock
    private ShipmentRepository shipmentRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private OrderAccessPolicy orderAccessPolicy;

    @InjectMocks
    private ShipmentServiceImpl shipmentService;

    @Test
    void createReturnsPendingShipmentForConfirmedOrder() {
        Order order = confirmedOrder("uuid");
        when(orderRepository.findByPublicId("uuid")).thenReturn(Optional.of(order));
        when(shipmentRepository.save(any(Shipment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Shipment shipment = shipmentService.create("uuid",
                new CreateShipmentRequest("Andreani", "TRK-1", address()), null);

        assertEquals(ShipmentStatus.PENDING, shipment.getStatus());
        assertEquals("Andreani", shipment.getCarrier());
        assertEquals("Ana", shipment.getAddress().getRecipientName());
        verify(orderAccessPolicy).assertCanManage(order, null);
    }

    @Test
    void createUsesOrderAddressWhenRequestHasNoAddress() {
        Order order = confirmedOrder("uuid");
        ReflectionTestUtils.setField(order, "shippingAddress",
                new Address("Ana", "Calle 1", "CABA", "BA", "1000", "AR", "123"));
        when(orderRepository.findByPublicId("uuid")).thenReturn(Optional.of(order));
        when(shipmentRepository.save(any(Shipment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Shipment shipment = shipmentService.create("uuid",
                new CreateShipmentRequest("Andreani", null, null), null);

        assertEquals("Ana", shipment.getAddress().getRecipientName());
    }

    @Test
    void createRejectsNonConfirmedOrder() {
        Order order = order("uuid");
        when(orderRepository.findByPublicId("uuid")).thenReturn(Optional.of(order));

        assertThrows(InvalidShipmentStateException.class, () -> shipmentService.create("uuid",
                new CreateShipmentRequest("Andreani", null, null), null));
        verify(shipmentRepository, never()).save(any(Shipment.class));
    }

    @Test
    void createRejectsOrderThatAlreadyHasShipment() {
        Order order = confirmedOrder("uuid");
        ReflectionTestUtils.setField(order, "id", 1L);
        when(orderRepository.findByPublicId("uuid")).thenReturn(Optional.of(order));
        when(shipmentRepository.existsByOrderId(1L)).thenReturn(true);

        assertThrows(InvalidShipmentStateException.class, () -> shipmentService.create("uuid",
                new CreateShipmentRequest("Andreani", null, null), null));
    }

    @Test
    void shipMarksShipmentAndOrderAsShipped() {
        Order order = confirmedOrder("uuid");
        Shipment shipment = new Shipment(order, "Andreani", null, address().toAddress());
        when(shipmentRepository.findByPublicId("ship")).thenReturn(Optional.of(shipment));
        when(shipmentRepository.save(shipment)).thenReturn(shipment);
        when(orderRepository.save(order)).thenReturn(order);

        Shipment shipped = shipmentService.ship("ship", "TRK-9", null);

        assertEquals(ShipmentStatus.SHIPPED, shipped.getStatus());
        assertEquals("TRK-9", shipped.getTrackingNumber());
        assertEquals(OrderStatus.SHIPPED, order.getStatus());
    }

    @Test
    void deliverMarksShipmentAndOrderAsDelivered() {
        Order order = confirmedOrder("uuid");
        Shipment shipment = new Shipment(order, "Andreani", "TRK-1", address().toAddress());
        shipment.ship("TRK-1");
        order.markShipped();
        when(shipmentRepository.findByPublicId("ship")).thenReturn(Optional.of(shipment));
        when(shipmentRepository.save(shipment)).thenReturn(shipment);
        when(orderRepository.save(order)).thenReturn(order);

        Shipment delivered = shipmentService.deliver("ship", null);

        assertEquals(ShipmentStatus.DELIVERED, delivered.getStatus());
        assertEquals(OrderStatus.DELIVERED, order.getStatus());
    }

    @Test
    void cancelPendingShipment() {
        Order order = confirmedOrder("uuid");
        Shipment shipment = new Shipment(order, "Andreani", null, address().toAddress());
        when(shipmentRepository.findByPublicId("ship")).thenReturn(Optional.of(shipment));
        when(shipmentRepository.save(shipment)).thenReturn(shipment);

        Shipment cancelled = shipmentService.cancel("ship", null);

        assertEquals(ShipmentStatus.CANCELLED, cancelled.getStatus());
    }

    @Test
    void cancelRejectsShippedShipment() {
        Order order = confirmedOrder("uuid");
        Shipment shipment = new Shipment(order, "Andreani", null, address().toAddress());
        shipment.ship("TRK-1");
        when(shipmentRepository.findByPublicId("ship")).thenReturn(Optional.of(shipment));

        assertThrows(InvalidShipmentStateException.class, () -> shipmentService.cancel("ship", null));
    }

    @Test
    void getByOrderThrowsWhenThereIsNoShipment() {
        Order order = confirmedOrder("uuid");
        ReflectionTestUtils.setField(order, "id", 1L);
        when(orderRepository.findByPublicId("uuid")).thenReturn(Optional.of(order));
        when(shipmentRepository.findByOrderId(1L)).thenReturn(Optional.empty());

        assertThrows(ShipmentNotFoundException.class, () -> shipmentService.getByOrder("uuid", null));
    }

    private Order confirmedOrder(String publicId) {
        Order order = order(publicId);
        order.confirm();
        return order;
    }

    private Order order(String publicId) {
        Order order = new Order(publicId, "token", "a@b.com", null);
        Product product = new Product("Camisa", "desc", new BigDecimal("100.00"), null, null, null, 10, null);
        ReflectionTestUtils.setField(product, "id", 1L);
        order.addItem(product, 1);
        order.recalculateTotals();
        return order;
    }

    private AddressRequest address() {
        return new AddressRequest("Ana", "Calle 1", "CABA", "BA", "1000", "AR", "123");
    }
}
