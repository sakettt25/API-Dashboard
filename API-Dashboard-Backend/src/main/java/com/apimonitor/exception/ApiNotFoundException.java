package com.apimonitor.exception;

/**
 * Thrown when an API monitor is not found or doesn't belong to the user.
 */
public class ApiNotFoundException extends RuntimeException {

    public ApiNotFoundException(String message) {
        super(message);
    }
}
