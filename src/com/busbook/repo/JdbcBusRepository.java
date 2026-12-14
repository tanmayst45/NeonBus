package com.busbook.repo;

import com.busbook.exception.BusBookingException;
import com.busbook.model.*;
import java.sql.*;
import java.util.*;

public class JdbcBusRepository implements BusRepository {
    private static final String COLS = "id, name, model, reg_no, bus_type, departure, base_fare, total_seats, rating, color";
    private final Database db;
    public JdbcBusRepository(Database db) { this.db = db; }

    @Override public void save(Bus b) throws BusBookingException {
        db.inTransaction(c -> {
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO buses (" + COLS + ") VALUES (?,?,?,?,?,?,?,?,?,?)")) {
                ps.setString(1, b.getId()); ps.setString(2, b.getName()); ps.setString(3, b.getModel());
                ps.setString(4, b.getRegNo()); ps.setString(5, b.getType()); ps.setString(6, b.getDeparture());
                ps.setInt(7, (int) b.getBaseFare()); ps.setInt(8, b.getTotalSeats());
                ps.setDouble(9, b.getRating()); ps.setString(10, b.getColor());
                ps.executeUpdate();
            }
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO bus_stops (bus_id, position, city, offset_min, km, point) VALUES (?,?,?,?,?,?)")) {
                int pos = 0;
                for (Stop s : b.getStops()) {
                    ps.setString(1, b.getId()); ps.setInt(2, pos++); ps.setString(3, s.getCity());
                    ps.setInt(4, s.getOffsetMin()); ps.setInt(5, s.getKm()); ps.setString(6, s.getPoint()); ps.addBatch();
                }
                ps.executeBatch();
            }
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO bus_features (bus_id, position, feature) VALUES (?,?,?)")) {
                int pos = 0;
                for (String f : b.getFeatures()) { ps.setString(1, b.getId()); ps.setInt(2, pos++); ps.setString(3, f); ps.addBatch(); }
                ps.executeBatch();
            }
            return null;
        });
    }

    @Override public boolean convertToSleeper(Bus b) throws BusBookingException {
        return db.inTransaction(c -> {
            try (PreparedStatement ps = c.prepareStatement("SELECT id FROM buses WHERE id = ? FOR UPDATE")) {
                ps.setString(1, b.getId()); ps.executeQuery();
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT 1 FROM bookings WHERE bus_id = ? AND status = 'CONFIRMED' AND travel_date >= ?")) {
                ps.setString(1, b.getId()); ps.setDate(2, java.sql.Date.valueOf(java.time.LocalDate.now()));
                try (ResultSet rs = ps.executeQuery()) { if (rs.next()) return false; }
            }
            try (PreparedStatement ps = c.prepareStatement("UPDATE buses SET bus_type = ?, total_seats = ?, model = ? WHERE id = ?")) {
                ps.setString(1, b.getType()); ps.setInt(2, b.getTotalSeats()); ps.setString(3, b.getModel()); ps.setString(4, b.getId());
                ps.executeUpdate();
            }
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM bus_features WHERE bus_id = ?")) {
                ps.setString(1, b.getId()); ps.executeUpdate();
            }
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO bus_features (bus_id, position, feature) VALUES (?,?,?)")) {
                int pos = 0;
                for (String f : b.getFeatures()) { ps.setString(1, b.getId()); ps.setInt(2, pos++); ps.setString(3, f); ps.addBatch(); }
                ps.executeBatch();
            }
            return true;
        });
    }

    @Override public long count() throws BusBookingException {
        return db.read(c -> {
            try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM buses")) {
                rs.next(); return rs.getLong(1);
            }
        });
    }

    @Override public Optional<Bus> findById(String id) throws BusBookingException {
        List<Bus> l = query("WHERE id = ?", id);
        return l.isEmpty() ? Optional.empty() : Optional.of(l.get(0));
    }
    @Override public List<Bus> findAll() throws BusBookingException { return query(""); }

    @Override public List<String> cities() throws BusBookingException {
        return db.read(c -> {
            List<String> out = new ArrayList<>();
            try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery("SELECT DISTINCT city FROM bus_stops ORDER BY city")) {
                while (rs.next()) out.add(rs.getString(1));
            }
            return out;
        });
    }

    private List<Bus> query(String where, String... params) throws BusBookingException {
        return db.read(c -> {
            Map<String, List<String>> features = new HashMap<>();
            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery("SELECT bus_id, feature FROM bus_features ORDER BY bus_id, position")) {
                while (rs.next()) features.computeIfAbsent(rs.getString(1), k -> new ArrayList<>()).add(rs.getString(2));
            }
            Map<String, List<Stop>> stops = new HashMap<>();
            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery("SELECT bus_id, city, offset_min, km, point FROM bus_stops ORDER BY bus_id, position")) {
                while (rs.next()) stops.computeIfAbsent(rs.getString(1), k -> new ArrayList<>())
                        .add(new Stop(rs.getString(2), rs.getInt(3), rs.getInt(4), rs.getString(5)));
            }
            List<Bus> out = new ArrayList<>();
            try (PreparedStatement ps = c.prepareStatement("SELECT " + COLS + " FROM buses " + where + " ORDER BY departure, id")) {
                for (int i = 0; i < params.length; i++) ps.setString(i + 1, params[i]);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String id = rs.getString(1);
                        out.add(BusFactory.create(rs.getString(5), id, rs.getString(2), rs.getString(3), rs.getString(4),
                                rs.getString(6), rs.getInt(7), rs.getInt(8), rs.getDouble(9), rs.getString(10),
                                features.getOrDefault(id, List.of()), stops.getOrDefault(id, List.of())));
                    }
                }
            }
            return out;
        });
    }
}
