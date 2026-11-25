package com.techretail.techretail_gateway.error;

public record ApiError(int status, String error, String message) {
}
