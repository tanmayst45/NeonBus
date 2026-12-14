package com.busbook.exception;

public class ResourceNotFoundException extends BusBookingException {
    public ResourceNotFoundException(String message) { super(message, 404); }
}
