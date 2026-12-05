package com.talentotech.backend_java.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.talentotech.backend_java.dto.CreatePaymentRequest;
import com.talentotech.backend_java.exception.InvalidPaymentStateException;
import com.talentotech.backend_java.exception.PaymentNotFoundException;
import com.talentotech.backend_java.model.Order;
import com.talentotech.backend_java.model.Payment;
import com.talentotech.backend_java.model.PaymentStatus;
import com.talentotech.backend_java.model.Product;
import com.talentotech.backend_java.repository.OrderRepository;
import com.talentotech.backend_java.repository.PaymentRepository;

@ExtendWith(MockitoExtension.class)
class PaymentServiceImplTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private OrderAccessPolicy orderAccessPolicy;

    @InjectMocks
    private PaymentServiceImpl paymentService;

    @Test
    void createReturnsPendingPayment() {
        Order order = orderWithTotal("uuid");
        when(orderRepository.findByPublicId("uuid")).thenReturn(Optional.of(order));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Payment payment = paymentService.create("uuid",
                new CreatePaymentRequest("CARD", new BigDecimal("200.00")), null);

        assertEquals(PaymentStatus.PENDING, payment.getStatus());
        assertEquals(new BigDecimal("200.00"), payment.getAmount());
        assertEquals("ARS", payment.getCurrency());
        verify(orderAccessPolicy).assertCanManage(order, null);
    }

    @Test
    void createUsesOrderTotalWhenAmountIsMissing() {
        Order order = orderWithTotal("uuid");
        when(orderRepository.findByPublicId("uuid")).thenReturn(Optional.of(order));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Payment payment = paymentService.create("uuid", new CreatePaymentRequest("CARD", null), null);

        assertEquals(new BigDecimal("200.00"), payment.getAmount());
    }

    @Test
    void createRejectsAmountThatDoesNotMatchTotal() {
        Order order = orderWithTotal("uuid");
        when(orderRepository.findByPublicId("uuid")).thenReturn(Optional.of(order));

        assertThrows(IllegalArgumentException.class, () -> paymentService.create("uuid",
                new CreatePaymentRequest("CARD", new BigDecimal("100.00")), null));
        verify(paymentRepository, never()).save(any(Payment.class));
    }

    @Test
    void createRejectsCancelledOrder() {
        Order order = orderWithTotal("uuid");
        order.cancel();
        when(orderRepository.findByPublicId("uuid")).thenReturn(Optional.of(order));

        assertThrows(InvalidPaymentStateException.class, () -> paymentService.create("uuid",
                new CreatePaymentRequest("CARD", null), null));
    }

    @Test
    void createRejectsOrderWithCapturedPayment() {
        Order order = orderWithTotal("uuid");
        ReflectionTestUtils.setField(order, "id", 1L);
        when(orderRepository.findByPublicId("uuid")).thenReturn(Optional.of(order));
        when(paymentRepository.existsByOrderIdAndStatus(1L, PaymentStatus.CAPTURED)).thenReturn(true);

        assertThrows(InvalidPaymentStateException.class, () -> paymentService.create("uuid",
                new CreatePaymentRequest("CARD", null), null));
    }

    @Test
    void captureGeneratesTransactionIdWhenMissing() {
        Payment payment = new Payment(orderWithTotal("uuid"), "CARD", new BigDecimal("200.00"));
        when(paymentRepository.findByPublicId("pay")).thenReturn(Optional.of(payment));
        when(paymentRepository.save(payment)).thenReturn(payment);

        Payment captured = paymentService.capture("pay", null, null);

        assertEquals(PaymentStatus.CAPTURED, captured.getStatus());
        assertTrue(captured.getTransactionId().startsWith("SIM-"));
    }

    @Test
    void captureUsesProvidedTransactionId() {
        Payment payment = new Payment(orderWithTotal("uuid"), "CARD", new BigDecimal("200.00"));
        when(paymentRepository.findByPublicId("pay")).thenReturn(Optional.of(payment));
        when(paymentRepository.save(payment)).thenReturn(payment);

        Payment captured = paymentService.capture("pay", "TX-1", null);

        assertEquals("TX-1", captured.getTransactionId());
    }

    @Test
    void refundCapturedPayment() {
        Payment payment = new Payment(orderWithTotal("uuid"), "CARD", new BigDecimal("200.00"));
        payment.capture("TX-1");
        when(paymentRepository.findByPublicId("pay")).thenReturn(Optional.of(payment));
        when(paymentRepository.save(payment)).thenReturn(payment);

        Payment refunded = paymentService.refund("pay", null);

        assertEquals(PaymentStatus.REFUNDED, refunded.getStatus());
    }

    @Test
    void refundRejectsPendingPayment() {
        Payment payment = new Payment(orderWithTotal("uuid"), "CARD", new BigDecimal("200.00"));
        when(paymentRepository.findByPublicId("pay")).thenReturn(Optional.of(payment));

        assertThrows(InvalidPaymentStateException.class, () -> paymentService.refund("pay", null));
    }

    @Test
    void getByOrderReturnsPayments() {
        Order order = orderWithTotal("uuid");
        ReflectionTestUtils.setField(order, "id", 1L);
        List<Payment> payments = List.of(new Payment(order, "CARD", new BigDecimal("200.00")));
        when(orderRepository.findByPublicId("uuid")).thenReturn(Optional.of(order));
        when(paymentRepository.findByOrderIdOrderByCreatedAtDesc(1L)).thenReturn(payments);

        assertSame(payments, paymentService.getByOrder("uuid", null));
    }

    @Test
    void captureThrowsWhenPaymentDoesNotExist() {
        when(paymentRepository.findByPublicId("missing")).thenReturn(Optional.empty());

        assertThrows(PaymentNotFoundException.class,
                () -> paymentService.capture("missing", null, null));
    }

    private Order orderWithTotal(String publicId) {
        Order order = new Order(publicId, "token", "a@b.com", null);
        Product product = new Product("Camisa", "desc", new BigDecimal("100.00"), null, null, null, 10, null);
        ReflectionTestUtils.setField(product, "id", 1L);
        order.addItem(product, 2);
        order.recalculateTotals();
        return order;
    }
}
