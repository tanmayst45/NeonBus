package com.busbook.exception;

public class AuthenticationException extends BusBookingException {
    public AuthenticationException(String message) { super(message, 401); }
}
