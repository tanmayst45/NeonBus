package com.busbook.repo;

import com.busbook.exception.BusBookingException;
import com.busbook.model.PasswordReset;
import java.sql.*;
import java.util.Optional;

public class JdbcPasswordResetRepository implements PasswordResetRepository {
    private final Database db;
    public JdbcPasswordResetRepository(Database db) { this.db = db; }

    @Override public void save(PasswordReset r) throws BusBookingException {
        db.inTransaction(c -> {
            try (PreparedStatement ps = c.prepareStatement(
                    "REPLACE INTO password_resets (user_id, salt, code_hash, expires_at, attempts) VALUES (?,?,?,?,0)")) {
                ps.setString(1, r.getUserId()); ps.setString(2, r.getSalt()); ps.setString(3, r.getCodeHash()); ps.setLong(4, r.getExpiresAt());
                ps.executeUpdate();
            }
            return null;
        });
    }

    @Override public Optional<PasswordReset> findByUser(String userId) throws BusBookingException {
        return db.read(c -> {
            try (PreparedStatement ps = c.prepareStatement("SELECT user_id, salt, code_hash, expires_at, attempts FROM password_resets WHERE user_id = ?")) {
                ps.setString(1, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? Optional.of(new PasswordReset(rs.getString(1), rs.getString(2), rs.getString(3), rs.getLong(4), rs.getInt(5)))
                                     : Optional.<PasswordReset>empty();
                }
            }
        });
    }

    @Override public void recordFailedAttempt(String userId) throws BusBookingException {
        db.inTransaction(c -> {
            try (PreparedStatement ps = c.prepareStatement("UPDATE password_resets SET attempts = attempts + 1 WHERE user_id = ?")) {
                ps.setString(1, userId); ps.executeUpdate();
            }
            return null;
        });
    }

    @Override public void delete(String userId) throws BusBookingException {
        db.inTransaction(c -> {
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM password_resets WHERE user_id = ?")) {
                ps.setString(1, userId); ps.executeUpdate();
            }
            return null;
        });
    }
}
