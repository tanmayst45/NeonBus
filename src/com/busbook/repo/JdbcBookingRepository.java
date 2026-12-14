package com.busbook.repo;

import com.busbook.exception.*;
import com.busbook.model.*;
import java.sql.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

public class JdbcBookingRepository implements BookingRepository {
    private final Database db;
    private final BusRepository buses;

    public JdbcBookingRepository(Database db, BusRepository buses) { this.db = db; this.buses = buses; }

    /**
     * One transaction: (1) lock this bus's row so bookings for the bus are serialised,
     * (2) check no live seat overlaps the requested stretch, (3) insert booking + seats.
     * Any exception rolls everything back.
     */
    @Override public void create(Booking b) throws BusBookingException {
        db.inTransaction(c -> {
            String busId = b.getBus().getId();
            try (PreparedStatement ps = c.prepareStatement("SELECT id FROM buses WHERE id = ? FOR UPDATE")) {
                ps.setString(1, busId);
                try (ResultSet rs = ps.executeQuery()) { if (!rs.next()) throw new ResourceNotFoundException("Bus not found"); }
            }
            String marks = String.join(",", Collections.nCopies(b.getSeats().size(), "?"));
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT seat_no FROM booking_seats WHERE bus_id = ? AND trip_date = ? AND active = 1 " +
                    "AND from_pos < ? AND to_pos > ? AND seat_no IN (" + marks + ") ORDER BY seat_no FOR UPDATE")) {
                int k = 1;
                ps.setString(k++, busId); ps.setDate(k++, java.sql.Date.valueOf(b.getTripDate()));
                ps.setInt(k++, b.getToPos()); ps.setInt(k++, b.getFromPos());
                for (int s : b.getSeats()) ps.setInt(k++, s);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) throw new SeatUnavailableException("Seat " + rs.getInt(1) + " was just booked by someone else for this stretch");
                }
            }
            // A seat beside a woman from another booking can only go to a woman. Travellers on the same booking are exempt.
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT 1 FROM booking_seats WHERE bus_id = ? AND trip_date = ? AND active = 1 " +
                    "AND from_pos < ? AND to_pos > ? AND seat_no = ? AND gender = 'F' FOR UPDATE")) {
                for (int i = 0; i < b.getSeats().size(); i++) {
                    if ("F".equals(b.getPassengers().get(i).getGender())) continue;
                    for (int beside : b.getBus().seatsBeside(b.getSeats().get(i))) {
                        ps.setString(1, busId); ps.setDate(2, java.sql.Date.valueOf(b.getTripDate()));
                        ps.setInt(3, b.getToPos()); ps.setInt(4, b.getFromPos()); ps.setInt(5, beside);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next()) throw new ValidationException("Seat " + b.getBus().seatLabel(b.getSeats().get(i))
                                    + " is beside a woman, so only a woman can book it");
                        }
                    }
                }
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO bookings (id, user_id, bus_id, travel_date, trip_date, from_pos, to_pos, amount, contact_phone, contact_email, status, from_point, to_point) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)")) {
                ps.setString(1, b.getId()); ps.setString(2, b.getUserId()); ps.setString(3, busId);
                ps.setDate(4, java.sql.Date.valueOf(b.getDate())); ps.setDate(5, java.sql.Date.valueOf(b.getTripDate()));
                ps.setInt(6, b.getFromPos()); ps.setInt(7, b.getToPos()); ps.setInt(8, b.getAmount()); ps.setString(9, b.getContactPhone()); ps.setString(10, b.getContactEmail()); ps.setString(11, "CONFIRMED");
                ps.setString(12, b.getFromPoint()); ps.setString(13, b.getToPoint());
                ps.executeUpdate();
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO booking_seats (booking_id, bus_id, trip_date, from_pos, to_pos, seat_no, passenger_name, age, gender, active) VALUES (?,?,?,?,?,?,?,?,?,1)")) {
                for (int i = 0; i < b.getSeats().size(); i++) {
                    ps.setString(1, b.getId()); ps.setString(2, busId); ps.setDate(3, java.sql.Date.valueOf(b.getTripDate()));
                    ps.setInt(4, b.getFromPos()); ps.setInt(5, b.getToPos());
                    Passenger p = b.getPassengers().get(i);
                    ps.setInt(6, b.getSeats().get(i)); ps.setString(7, p.getName()); ps.setInt(8, p.getAge()); ps.setString(9, p.getGender());
                    ps.addBatch();
                }
                ps.executeBatch();
            }
            return null;
        });
    }

    @Override public void cancel(String bookingId) throws BusBookingException {
        db.inTransaction(c -> {
            try (PreparedStatement ps = c.prepareStatement("UPDATE bookings SET status = 'CANCELLED' WHERE id = ? AND status = 'CONFIRMED'")) {
                ps.setString(1, bookingId);
                if (ps.executeUpdate() == 0) throw new ValidationException("Booking is already cancelled");
            }
            try (PreparedStatement ps = c.prepareStatement("UPDATE booking_seats SET active = 0 WHERE booking_id = ?")) {
                ps.setString(1, bookingId);
                ps.executeUpdate();
            }
            return null;
        });
    }

    @Override public Optional<Booking> findById(String id) throws BusBookingException {
        List<Booking> l = load("WHERE b.id = ?", id);
        return l.isEmpty() ? Optional.empty() : Optional.of(l.get(0));
    }
    @Override public List<Booking> findByUser(String userId) throws BusBookingException { return load("WHERE b.user_id = ?", userId); }

    @Override public Map<Integer, String> bookedSeats(String busId, LocalDate tripDate, int fromPos, int toPos) throws BusBookingException {
        return db.read(c -> {
            Map<Integer, String> out = new TreeMap<>();
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT seat_no, gender FROM booking_seats WHERE bus_id = ? AND trip_date = ? AND active = 1 " +
                    "AND from_pos < ? AND to_pos > ? ORDER BY seat_no")) {
                ps.setString(1, busId); ps.setDate(2, java.sql.Date.valueOf(tripDate)); ps.setInt(3, toPos); ps.setInt(4, fromPos);
                try (ResultSet rs = ps.executeQuery()) { while (rs.next()) out.put(rs.getInt(1), rs.getString(2)); }
            }
            return out;
        });
    }

    private static class Row {
        String id, userId, busId, date, tripDate, status, phone, email, fromPoint, toPoint; int fromPos, toPos, amount; Instant created;
        final List<Integer> seats = new ArrayList<>(); final List<Passenger> people = new ArrayList<>();
    }

    private List<Booking> load(String where, String param) throws BusBookingException {
        Map<String, Row> rows = db.read(c -> {
            Map<String, Row> out = new LinkedHashMap<>();
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT b.id, b.user_id, b.bus_id, b.travel_date, b.trip_date, b.from_pos, b.to_pos, b.amount, b.status, b.created_at, b.contact_phone, b.contact_email, " +
                    "s.seat_no, s.passenger_name, s.age, s.gender, b.from_point, b.to_point FROM bookings b JOIN booking_seats s ON s.booking_id = b.id " + where +
                    " ORDER BY b.travel_date DESC, b.created_at DESC, b.id, s.seat_no")) {
                ps.setString(1, param);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Row r = out.computeIfAbsent(rs.getString(1), k -> new Row());
                        r.id = rs.getString(1); r.userId = rs.getString(2); r.busId = rs.getString(3);
                        r.date = rs.getDate(4).toLocalDate().toString(); r.tripDate = rs.getDate(5).toLocalDate().toString();
                        r.fromPos = rs.getInt(6); r.toPos = rs.getInt(7); r.amount = rs.getInt(8);
                        r.status = rs.getString(9); r.created = rs.getTimestamp(10).toInstant();
                        r.phone = rs.getString(11); r.email = rs.getString(12);
                        r.fromPoint = rs.getString(17); r.toPoint = rs.getString(18);
                        r.seats.add(rs.getInt(13)); r.people.add(new Passenger(rs.getString(14), rs.getInt(15), rs.getString(16)));
                    }
                }
            }
            return out;
        });
        Map<String, Bus> byId = new HashMap<>();
        for (Bus b : buses.findAll()) byId.put(b.getId(), b);
        List<Booking> list = new ArrayList<>();
        for (Row r : rows.values())
            list.add(new Booking(r.id, r.userId, byId.get(r.busId), r.date, r.tripDate, r.fromPos, r.toPos,
                    r.seats, r.people, r.amount, r.created, r.status, r.phone, r.email, r.fromPoint, r.toPoint));
        return list;
    }
}
