package com.busbook.repo;

import com.busbook.exception.BusBookingException;
import com.busbook.model.User;
import java.util.Optional;

public interface UserRepository {
    void save(User user) throws BusBookingException;
    Optional<User> findById(String id) throws BusBookingException;
    Optional<User> findByEmail(String email) throws BusBookingException;
    void updatePassword(String userId, String salt, String passwordHash) throws BusBookingException;
    /** Throws DuplicateAccountException if another account already uses the email. */
    void updateProfile(String userId, String name, String email, String phone) throws BusBookingException;
    /** Deletes the account together with all of its bookings (their seats are released). */
    void delete(String userId) throws BusBookingException;
}
