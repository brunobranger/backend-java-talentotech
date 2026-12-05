package com.talentotech.backend_java.service;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

import com.talentotech.backend_java.model.Order;
import com.talentotech.backend_java.model.Role;
import com.talentotech.backend_java.model.User;

/**
 * Regla de acceso a órdenes: las órdenes de invitado se gestionan con el
 * publicId (capability token); las órdenes de un usuario requieren ser el dueño
 * o ADMIN.
 */
@Component
public class OrderAccessPolicy {

    public void assertCanManage(Order order, User actor) {
        User owner = order.getUser();
        if (owner == null) {
            return;
        }
        if (actor == null) {
            throw new AccessDeniedException("Authentication is required to manage this order");
        }
        if (actor.getRole() == Role.ADMIN) {
            return;
        }
        if (!owner.getId().equals(actor.getId())) {
            throw new AccessDeniedException("You are not allowed to manage this order");
        }
    }
}
