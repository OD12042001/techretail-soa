package com.techretail.techretail_pago.error;

/** Sobre de error unico del modulo: {@code {"status","error","message"}}. */
public record ApiError(int status, String error, String message) {
}
