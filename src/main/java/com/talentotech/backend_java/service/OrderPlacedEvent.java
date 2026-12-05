package com.talentotech.backend_java.service;

/**
 * Se publica cuando un pedido se creó correctamente. El listener lo procesa
 * después del commit para no enviar emails de pedidos que terminaron en rollback.
 */
public record OrderPlacedEvent(String publicId) {
}
