package com.talentotech.backend_java.service;

import com.resend.services.emails.model.SendEmailRequest;

/**
 * Punto único de salida hacia Resend. Se abstrae para poder testear el
 * servicio de emails sin hacer llamadas HTTP reales.
 */
@FunctionalInterface
public interface EmailSender {

    void send(SendEmailRequest request);
}
