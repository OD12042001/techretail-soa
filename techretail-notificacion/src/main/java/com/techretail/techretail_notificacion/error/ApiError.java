package com.techretail.techretail_notificacion.error;

/** Sobre unico de error: {@code status}, {@code error} y {@code message}. */
public record ApiError(int status, String error, String message) {
}
