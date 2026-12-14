package com.busbook.repo;

import com.busbook.exception.BusBookingException;
import com.busbook.model.Booking;
import java.time.LocalDate;
import java.util.*;

public interface BookingRepository {
    /** Atomically stores the booking and its seats. Throws SeatUnavailableException if any seat overlaps. */
    void create(Booking booking) throws BusBookingException;
    /** Atomically marks the booking cancelled and frees its seats. */
    void cancel(String bookingId) throws BusBookingException;
    Optional<Booking> findById(String id) throws BusBookingException;
    List<Booking> findByUser(String userId) throws BusBookingException;
    /** Seats taken on this bus run for ANY part of the stretch [fromPos, toPos). */
    /** seat number -> gender (M/F/O) of the passenger holding it. Names are never exposed. */
    Map<Integer, String> bookedSeats(String busId, LocalDate tripDate, int fromPos, int toPos) throws BusBookingException;
}
