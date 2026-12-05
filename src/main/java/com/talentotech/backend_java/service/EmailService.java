package com.talentotech.backend_java.service;

import com.talentotech.backend_java.model.Order;

/**
 * Envío de emails transaccionales.
 *
 * <p>Las implementaciones no deben propagar errores de envío: una falla del
 * proveedor de email no puede romper un checkout ni una operación de negocio.
 */
public interface EmailService {

    /**
     * Envía la confirmación de un pedido recién creado.
     *
     * @param order pedido con sus ítems y totales ya calculados
     */
    void sendOrderConfirmation(Order order);
}
