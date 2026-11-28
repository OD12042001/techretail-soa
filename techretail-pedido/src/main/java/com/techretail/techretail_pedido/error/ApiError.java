package com.techretail.techretail_pedido.error;

public record ApiError(int status, String error, String message) {
}
