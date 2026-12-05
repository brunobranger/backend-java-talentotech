package com.talentotech.backend_java.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.talentotech.backend_java.dto.CreatePaymentRequest;
import com.talentotech.backend_java.exception.InvalidPaymentStateException;
import com.talentotech.backend_java.exception.OrderNotFoundException;
import com.talentotech.backend_java.exception.PaymentNotFoundException;
import com.talentotech.backend_java.model.Order;
import com.talentotech.backend_java.model.OrderStatus;
import com.talentotech.backend_java.model.Payment;
import com.talentotech.backend_java.model.PaymentStatus;
import com.talentotech.backend_java.model.User;
import com.talentotech.backend_java.repository.OrderRepository;
import com.talentotech.backend_java.repository.PaymentRepository;

@Service
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final OrderAccessPolicy orderAccessPolicy;

    public PaymentServiceImpl(PaymentRepository paymentRepository, OrderRepository orderRepository,
            OrderAccessPolicy orderAccessPolicy) {
        this.paymentRepository = paymentRepository;
        this.orderRepository = orderRepository;
        this.orderAccessPolicy = orderAccessPolicy;
    }

    @Override
    @Transactional
    public Payment create(String orderPublicId, CreatePaymentRequest request, User actor) {
        Order order = getOrder(orderPublicId);
        orderAccessPolicy.assertCanManage(order, actor);

        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new InvalidPaymentStateException("A cancelled order cannot be paid");
        }
        if (paymentRepository.existsByOrderIdAndStatus(order.getId(), PaymentStatus.CAPTURED)) {
            throw new InvalidPaymentStateException("The order already has a captured payment");
        }

        BigDecimal amount = request.amount() != null ? request.amount() : order.getTotal();
        if (amount.compareTo(order.getTotal()) != 0) {
            throw new IllegalArgumentException("Payment amount must match the order total");
        }

        return paymentRepository.save(new Payment(order, request.provider(), amount));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Payment> getByOrder(String orderPublicId, User actor) {
        Order order = getOrder(orderPublicId);
        orderAccessPolicy.assertCanManage(order, actor);
        return paymentRepository.findByOrderIdOrderByCreatedAtDesc(order.getId());
    }

    @Override
    @Transactional
    public Payment capture(String publicId, String transactionId, User actor) {
        Payment payment = getPayment(publicId);
        orderAccessPolicy.assertCanManage(payment.getOrder(), actor);

        String resolvedTransactionId = transactionId == null || transactionId.isBlank()
                ? "SIM-" + UUID.randomUUID()
                : transactionId;
        payment.capture(resolvedTransactionId);
        return paymentRepository.save(payment);
    }

    @Override
    @Transactional
    public Payment refund(String publicId, User actor) {
        Payment payment = getPayment(publicId);
        orderAccessPolicy.assertCanManage(payment.getOrder(), actor);
        payment.refund();
        return paymentRepository.save(payment);
    }

    @Override
    @Transactional
    public Payment fail(String publicId, User actor) {
        Payment payment = getPayment(publicId);
        orderAccessPolicy.assertCanManage(payment.getOrder(), actor);
        payment.fail();
        return paymentRepository.save(payment);
    }

    private Order getOrder(String orderPublicId) {
        return orderRepository.findByPublicId(orderPublicId)
                .orElseThrow(() -> new OrderNotFoundException(orderPublicId));
    }

    private Payment getPayment(String publicId) {
        return paymentRepository.findByPublicId(publicId)
                .orElseThrow(() -> new PaymentNotFoundException(publicId));
    }
}
