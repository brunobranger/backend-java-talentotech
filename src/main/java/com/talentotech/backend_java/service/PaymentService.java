package com.talentotech.backend_java.service;

import java.util.List;

import com.talentotech.backend_java.dto.CreatePaymentRequest;
import com.talentotech.backend_java.model.Payment;
import com.talentotech.backend_java.model.User;

public interface PaymentService {

    Payment create(String orderPublicId, CreatePaymentRequest request, User actor);

    List<Payment> getByOrder(String orderPublicId, User actor);

    Payment capture(String publicId, String transactionId, User actor);

    Payment refund(String publicId, User actor);

    Payment fail(String publicId, User actor);
}
