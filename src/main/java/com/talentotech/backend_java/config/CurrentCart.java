package com.talentotech.backend_java.config;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Resuelve el carrito actual del request. Hoy se identifica con el header
 * X-Cart-Token; cuando se agregue JWT, el resolver puede pasar a leer el usuario
 * autenticado sin cambiar los controllers.
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface CurrentCart {
}
