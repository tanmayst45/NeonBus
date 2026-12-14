package com.busbook.exception;

public class DuplicateAccountException extends BusBookingException {
    public DuplicateAccountException(String message) { super(message, 409); }
}
