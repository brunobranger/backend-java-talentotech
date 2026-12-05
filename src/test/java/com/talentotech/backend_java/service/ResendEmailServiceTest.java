package com.talentotech.backend_java.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.resend.services.emails.model.SendEmailRequest;
import com.talentotech.backend_java.config.MailProperties;
import com.talentotech.backend_java.model.Order;
import com.talentotech.backend_java.model.Product;

class ResendEmailServiceTest {

    private static final MailProperties DISABLED = new MailProperties(
            false, "", "onboarding@resend.dev", "Etiqueta", "", "http://localhost:5173");
    private static final MailProperties MISSING_KEY = new MailProperties(
            true, "", "onboarding@resend.dev", "Etiqueta", "", "http://localhost:5173");
    private static final MailProperties ENABLED = new MailProperties(
            true, "re_test", "onboarding@resend.dev", "Etiqueta", "soporte@example.com", "http://localhost:5173");

    @Test
    void doesNothingWhenEmailIsDisabled() {
        EmailSender sender = mock(EmailSender.class);
        ResendEmailService service = new ResendEmailService(DISABLED, sender);

        assertDoesNotThrow(() -> service.sendOrderConfirmation(order()));

        verifyNoInteractions(sender);
    }

    @Test
    void doesNothingWhenApiKeyIsMissing() {
        EmailSender sender = mock(EmailSender.class);
        ResendEmailService service = new ResendEmailService(MISSING_KEY, sender);

        assertDoesNotThrow(() -> service.sendOrderConfirmation(order()));

        verifyNoInteractions(sender);
    }

    @Test
    void sendsOrderConfirmationWhenConfigured() {
        EmailSender sender = mock(EmailSender.class);
        ResendEmailService service = new ResendEmailService(ENABLED, sender);

        service.sendOrderConfirmation(order());

        ArgumentCaptor<SendEmailRequest> captor = ArgumentCaptor.forClass(SendEmailRequest.class);
        verify(sender).send(captor.capture());

        SendEmailRequest request = captor.getValue();
        assertEquals("Etiqueta <onboarding@resend.dev>", request.getFrom());
        assertEquals("cliente@example.com", request.getTo().get(0));
        assertEquals("Recibimos tu pedido order-1", request.getSubject());
        assertTrue(request.getHtml().contains("order-1"));
        assertTrue(request.getHtml().contains("Camisa"));
        assertTrue(request.getText().contains("Camisa"));
    }

    @Test
    void doesNotPropagateSenderFailures() {
        EmailSender sender = mock(EmailSender.class);
        doThrow(new RuntimeException("boom")).when(sender).send(any(SendEmailRequest.class));
        ResendEmailService service = new ResendEmailService(ENABLED, sender);

        assertDoesNotThrow(() -> service.sendOrderConfirmation(order()));
    }

    private Order order() {
        Product product = new Product("Camisa", "desc", new BigDecimal("100.00"), null, null, null, 10, null);
        Order order = new Order("order-1", "cart-token", "cliente@example.com", "Entregar por la tarde");
        order.addItem(product, 2);
        order.recalculateTotals();
        return order;
    }
}
