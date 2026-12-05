package com.talentotech.backend_java.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.talentotech.backend_java.config.CurrentUser;
import com.talentotech.backend_java.dto.CapturePaymentRequest;
import com.talentotech.backend_java.dto.CreatePaymentRequest;
import com.talentotech.backend_java.dto.PaymentResponse;
import com.talentotech.backend_java.model.Payment;
import com.talentotech.backend_java.model.User;
import com.talentotech.backend_java.service.PaymentService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api")
@Validated
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/orders/{orderPublicId}/payments")
    public ResponseEntity<PaymentResponse> createPayment(
            @PathVariable String orderPublicId,
            @Valid @RequestBody CreatePaymentRequest request,
            @CurrentUser User user) {
        Payment payment = paymentService.create(orderPublicId, request, user);
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/payments/{publicId}")
                .buildAndExpand(payment.getPublicId())
                .toUri();
        return ResponseEntity.created(location).body(PaymentResponse.from(payment));
    }

    @GetMapping("/orders/{orderPublicId}/payments")
    public List<PaymentResponse> getPayments(@PathVariable String orderPublicId, @CurrentUser User user) {
        return paymentService.getByOrder(orderPublicId, user).stream()
                .map(PaymentResponse::from)
                .toList();
    }

    @PatchMapping("/payments/{publicId}/capture")
    public PaymentResponse capture(
            @PathVariable String publicId,
            @Valid @RequestBody(required = false) CapturePaymentRequest request,
            @CurrentUser User user) {
        String transactionId = request != null ? request.transactionId() : null;
        return PaymentResponse.from(paymentService.capture(publicId, transactionId, user));
    }

    @PatchMapping("/payments/{publicId}/refund")
    public PaymentResponse refund(@PathVariable String publicId, @CurrentUser User user) {
        return PaymentResponse.from(paymentService.refund(publicId, user));
    }

    @PatchMapping("/payments/{publicId}/fail")
    public PaymentResponse fail(@PathVariable String publicId, @CurrentUser User user) {
        return PaymentResponse.from(paymentService.fail(publicId, user));
    }
}
