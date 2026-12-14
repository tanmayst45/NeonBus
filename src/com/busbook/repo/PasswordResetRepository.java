package com.busbook.repo;

import com.busbook.exception.BusBookingException;
import com.busbook.model.PasswordReset;
import java.util.Optional;

public interface PasswordResetRepository {
    /** Stores a new reset for the user, replacing any earlier one. */
    void save(PasswordReset reset) throws BusBookingException;
    Optional<PasswordReset> findByUser(String userId) throws BusBookingException;
    void recordFailedAttempt(String userId) throws BusBookingException;
    void delete(String userId) throws BusBookingException;
}
