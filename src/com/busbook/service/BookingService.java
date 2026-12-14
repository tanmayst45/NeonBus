package com.busbook.service;

import com.busbook.exception.*;
import com.busbook.model.*;
import com.busbook.repo.BookingRepository;
import com.busbook.util.Validation;
import java.time.LocalDate;
import java.util.*;

public class BookingService {
    private static final int MAX_SEATS = 6;
    private final BookingRepository repo;
    private final BusService buses;

    public BookingService(BookingRepository repo, BusService buses) { this.repo = repo; this.buses = buses; }

    public Booking book(User user, String busId, String date, String from, String to, List<Integer> seats,
                        List<Passenger> passengers, String phone, String email,
                        String pickupPoint, String dropPoint)
            throws BusBookingException {
        if (seats == null || seats.isEmpty()) throw new ValidationException("Select at least one seat");
        if (seats.size() > MAX_SEATS) throw new ValidationException("You can book up to " + MAX_SEATS + " seats at once");
        if (new HashSet<>(seats).size() != seats.size()) throw new ValidationException("Duplicate seats selected");
        if (passengers == null || passengers.size() != seats.size()) throw new ValidationException("Enter a passenger name for every seat");
        for (Passenger p : passengers) {
            if (Validation.require(p.getName(), "Passenger name").length() > 60) throw new ValidationException("Passenger name is too long");
            if (p.getAge() < 1 || p.getAge() > 110) throw new ValidationException("Enter a valid age for " + p.getName());
            if (!p.getGender().matches("[MFO]")) throw new ValidationException("Select a gender for " + p.getName());
        }
        String mobile = Validation.phone(phone), mail = Validation.email(email);
        LocalDate boarding = Validation.travelDate(date);
        Bus bus = buses.find(busId);
        int[] seg = buses.segment(bus, Validation.require(from, "Boarding city"), Validation.require(to, "Drop-off city"));
        for (int s : seats)
            if (s < 1 || s > bus.getTotalSeats()) throw new SeatUnavailableException("Seat " + s + " does not exist on this bus");

        Set<Integer> ladies = new HashSet<>(bus.ladiesSeats());
        for (int i = 0; i < seats.size(); i++)
            if (ladies.contains(seats.get(i)) && !"F".equals(passengers.get(i).getGender()))
                throw new ValidationException("Seat " + bus.seatLabel(seats.get(i)) + " is reserved for women passengers");

        if (pickupPoint == null || !CityPoints.of(bus.getStops().get(seg[0])).contains(pickupPoint))
            throw new ValidationException("Choose a pick-up point");
        if (dropPoint == null || !CityPoints.of(bus.getStops().get(seg[1])).contains(dropPoint))
            throw new ValidationException("Choose a drop point");

        Booking booking = Booking.create(user, bus, boarding, seg[0], seg[1], seats, passengers, mobile, mail, pickupPoint, dropPoint);
        repo.create(booking);   // atomic: booking + seats stored together, or nothing at all
        return booking;
    }

    /** The caller's own booking, or "not found" (so one user cannot probe another's PNRs). */
    public Booking get(User user, String bookingId) throws BusBookingException {
        return repo.findById(bookingId).filter(b -> b.getUserId().equals(user.getId()))
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));
    }

    public List<Booking> forUser(User user) throws BusBookingException { return repo.findByUser(user.getId()); }

    public Booking cancel(User user, String bookingId) throws BusBookingException {
        Booking b = repo.findById(bookingId).filter(x -> x.getUserId().equals(user.getId()))
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));
        if (LocalDate.parse(b.getDate()).isBefore(LocalDate.now())) throw new ValidationException("Past trips cannot be cancelled");
        repo.cancel(bookingId);
        return repo.findById(bookingId).orElse(b);
    }
}
