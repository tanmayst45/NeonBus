package com.busbook.repo;

import com.busbook.exception.BusBookingException;
import com.busbook.exception.DuplicateAccountException;
import com.busbook.model.User;
import java.sql.*;
import java.util.Optional;

public class JdbcUserRepository implements UserRepository {
    private static final String COLS = "id, name, email, salt, password_hash, phone";
    private final Database db;
    public JdbcUserRepository(Database db) { this.db = db; }

    @Override public void save(User u) throws BusBookingException {
        db.inTransaction(c -> {
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO users (" + COLS + ") VALUES (?,?,?,?,?,?)")) {
                ps.setString(1, u.getId()); ps.setString(2, u.getName()); ps.setString(3, u.getEmail());
                ps.setString(4, u.getSalt()); ps.setString(5, u.getPasswordHash()); ps.setString(6, u.getPhone());
                ps.executeUpdate();
            } catch (SQLIntegrityConstraintViolationException dup) {      // UNIQUE(email) tripped
                throw new DuplicateAccountException("An account with this email already exists");
            }
            return null;
        });
    }

    @Override public void updatePassword(String userId, String salt, String passwordHash) throws BusBookingException {
        db.inTransaction(c -> {
            try (PreparedStatement ps = c.prepareStatement("UPDATE users SET salt = ?, password_hash = ? WHERE id = ?")) {
                ps.setString(1, salt); ps.setString(2, passwordHash); ps.setString(3, userId);
                ps.executeUpdate();
            }
            return null;
        });
    }

    @Override public void updateProfile(String userId, String name, String email, String phone) throws BusBookingException {
        db.inTransaction(c -> {
            try (PreparedStatement ps = c.prepareStatement("UPDATE users SET name = ?, email = ?, phone = ? WHERE id = ?")) {
                ps.setString(1, name); ps.setString(2, email); ps.setString(3, phone); ps.setString(4, userId);
                ps.executeUpdate();
            } catch (SQLIntegrityConstraintViolationException dup) {
                throw new DuplicateAccountException("Another account already uses this email");
            }
            return null;
        });
    }

    @Override public void delete(String userId) throws BusBookingException {
        db.inTransaction(c -> {      // one transaction: either everything goes or nothing does
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM bookings WHERE user_id = ?")) {   // booking_seats cascade
                ps.setString(1, userId); ps.executeUpdate();
            }
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM users WHERE id = ?")) {         // password_resets cascade
                ps.setString(1, userId); ps.executeUpdate();
            }
            return null;
        });
    }

    @Override public Optional<User> findById(String id) throws BusBookingException { return one("id", id); }
    @Override public Optional<User> findByEmail(String email) throws BusBookingException { return one("email", email); }

    private Optional<User> one(String column, String value) throws BusBookingException {
        return db.read(c -> {
            try (PreparedStatement ps = c.prepareStatement("SELECT " + COLS + " FROM users WHERE " + column + " = ?")) {
                ps.setString(1, value);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next()
                            ? Optional.of(new User(rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5), rs.getString(6)))
                            : Optional.<User>empty();
                }
            }
        });
    }
}
