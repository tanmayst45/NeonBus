package com.busbook.model;

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

public class Booking implements Identifiable {
    private final String id, userId, date, tripDate, status, contactPhone, contactEmail, fromPoint, toPoint;
    private final Bus bus;
    private final int fromPos, toPos, amount;
    private final List<Integer> seats;
    private final List<Passenger> passengers;
    private final Instant createdAt;

    /** Rehydrated from the database. */
    public Booking(String id, String userId, Bus bus, String date, String tripDate, int fromPos, int toPos,
                   List<Integer> seats, List<Passenger> passengers, int amount, Instant createdAt, String status,
                   String contactPhone, String contactEmail,
                   String fromPoint, String toPoint) {
        this.fromPoint = fromPoint == null || fromPoint.isBlank() ? bus.getStops().get(fromPos).getPoint() : fromPoint;
        this.toPoint = toPoint == null || toPoint.isBlank() ? bus.getStops().get(toPos).getPoint() : toPoint;
        this.id = id; this.userId = userId; this.bus = bus; this.date = date; this.tripDate = tripDate;
        this.fromPos = fromPos; this.toPos = toPos; this.seats = List.copyOf(seats);
        this.passengers = List.copyOf(passengers); this.amount = amount; this.createdAt = createdAt;
        this.status = status; this.contactPhone = contactPhone; this.contactEmail = contactEmail;
    }

    /** New booking. `boarding` is the date the passenger boards; the bus "run" date is derived from it. */
    public static Booking create(User user, Bus bus, LocalDate boarding, int from, int to, List<Integer> seats,
                                 List<Passenger> passengers, String phone, String email,
                                 String fromPoint, String toPoint) {
        LocalDate trip = boarding.minusDays(bus.dayShift(from));
        int amount = (int) Math.round((double) bus.fare(from, to) * seats.size() * 1.05);   // + 5% GST
        String id = "BK" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return new Booking(id, user.getId(), bus, boarding.toString(), trip.toString(), from, to, seats, passengers,
                amount, Instant.now(), "CONFIRMED", phone, email, fromPoint, toPoint);
    }

    @Override public String getId() { return id; }
    public String getUserId() { return userId; }
    public Bus getBus() { return bus; }
    public String getDate() { return date; }
    public String getTripDate() { return tripDate; }
    public int getFromPos() { return fromPos; }
    public int getToPos() { return toPos; }
    public List<Integer> getSeats() { return seats; }
    public List<Passenger> getPassengers() { return passengers; }
    public int getAmount() { return amount; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public String getContactPhone() { return contactPhone; }
    public String getContactEmail() { return contactEmail; }

    public String getFromPoint() { return fromPoint; }
    public String getToPoint() { return toPoint; }

    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        Stop a = bus.getStops().get(fromPos), z = bus.getStops().get(toPos);
        m.put("id", id); m.put("status", status); m.put("busId", bus.getId());
        m.put("busName", bus.getName()); m.put("model", bus.getModel()); m.put("regNo", bus.getRegNo());
        m.put("color", bus.getColor()); m.put("type", bus.getType());
        m.put("from", a.getCity()); m.put("to", z.getCity()); m.put("fromPoint", fromPoint); m.put("toPoint", toPoint);
        m.put("date", date); m.put("departure", bus.clock(fromPos)); m.put("arrival", bus.arrivalLabel(fromPos, toPos));
        m.put("durationMin", bus.durationMin(fromPos, toPos));
        m.put("seats", seats); m.put("seatLabels", seats.stream().map(bus::seatLabel).collect(Collectors.toList()));
        m.put("passengers", passengers.stream().map(Passenger::toMap).collect(Collectors.toList()));
        m.put("amount", amount); m.put("contactPhone", contactPhone); m.put("contactEmail", contactEmail);
        m.put("createdAt", createdAt.toString());
        return m;
    }
}
