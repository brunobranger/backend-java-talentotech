package com.talentotech.backend_java.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.talentotech.backend_java.repository.OrderRepository;

/**
 * Envía la confirmación de compra después de que la transacción del checkout
 * commiteó. La orden se vuelve a leer dentro de una transacción nueva para
 * poder acceder a sus ítems de forma segura (la entidad original ya está
 * detached).
 */
@Component
public class OrderEmailListener {

    private static final Logger log = LoggerFactory.getLogger(OrderEmailListener.class);

    private final OrderRepository orderRepository;
    private final EmailService emailService;

    public OrderEmailListener(OrderRepository orderRepository, EmailService emailService) {
        this.orderRepository = orderRepository;
        this.emailService = emailService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public void onOrderPlaced(OrderPlacedEvent event) {
        try {
            orderRepository.findByPublicId(event.publicId())
                    .ifPresent(emailService::sendOrderConfirmation);
        } catch (RuntimeException ex) {
            log.error("No se pudo preparar el email del pedido {}", event.publicId(), ex);
        }
    }
}
