package com.busbook.exception;

public class SeatUnavailableException extends BusBookingException {
    public SeatUnavailableException(String message) { super(message, 409); }
}
