package com.busbook.service;

import com.busbook.exception.*;
import com.busbook.model.PasswordReset;
import com.busbook.model.User;
import com.busbook.repo.PasswordResetRepository;
import com.busbook.repo.UserRepository;
import com.busbook.util.Validation;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class AuthService {
    private static final long RESET_TTL_MS = 10 * 60 * 1000L;   // a reset code lives for 10 minutes
    private static final int MAX_RESET_ATTEMPTS = 5;

    private final UserRepository users;
    private final PasswordResetRepository resets;
    private final Mailer mailer;
    private final Map<String, String> sessions = new ConcurrentHashMap<>(); // token -> userId
    private final SecureRandom random = new SecureRandom();

    public AuthService(UserRepository users, PasswordResetRepository resets, Mailer mailer) {
        this.users = users; this.resets = resets; this.mailer = mailer;
    }

    public User register(String name, String email, String password) throws BusBookingException {
        name = Validation.require(name, "Name");
        if (name.length() > 100) throw new ValidationException("Name is too long");
        email = Validation.email(email);
        checkPassword(password);
        if (users.findByEmail(email).isPresent()) throw new DuplicateAccountException("An account with this email already exists");
        String salt = newSalt();
        User u = new User(name, email, salt, hash(password, salt));
        users.save(u);   // UNIQUE(email) in MySQL also guards against two simultaneous sign-ups
        return u;
    }

    public User login(String email, String password) throws BusBookingException {
        User u = users.findByEmail(Validation.email(email))
                .orElseThrow(() -> new AuthenticationException("Invalid email or password"));
        if (!sameHash(hash(password == null ? "" : password, u.getSalt()), u.getPasswordHash()))
            throw new AuthenticationException("Invalid email or password");
        return u;
    }

    public String openSession(User u) {
        String token = UUID.randomUUID().toString();
        sessions.put(token, u.getId());
        return token;
    }

    public User authenticate(String token) throws BusBookingException {
        String userId = token == null ? null : sessions.get(token);
        if (userId == null) throw new AuthenticationException("Session expired - please log in again");
        return users.findById(userId).orElseThrow(() -> new AuthenticationException("Session expired - please log in again"));
    }

    // ---------------- profile ----------------

    /** Edits username, email and (optional) mobile number. Returns the saved account. */
    public User updateProfile(User u, String name, String email, String phone) throws BusBookingException {
        String n = Validation.require(name, "Username");
        if (n.length() > 100) throw new ValidationException("Username is too long");
        String e = Validation.email(email);
        String ph = phone == null || phone.isBlank() ? "" : Validation.phone(phone);
        Optional<User> other = users.findByEmail(e);
        if (other.isPresent() && !other.get().getId().equals(u.getId())) throw new DuplicateAccountException("Another account already uses this email");
        users.updateProfile(u.getId(), n, e, ph);
        return users.findById(u.getId()).orElseThrow(() -> new ResourceNotFoundException("Account not found"));
    }

    /** Permanently deletes the account and its bookings. The password must be re-entered to confirm. */
    public void deleteAccount(User u, String password) throws BusBookingException {
        if (!sameHash(hash(password == null ? "" : password, u.getSalt()), u.getPasswordHash()))
            throw new ValidationException("That password is not correct");       // 400, so the page does not sign the user out
        users.delete(u.getId());
        sessions.values().removeIf(id -> id.equals(u.getId()));
    }

    // ---------------- forgot / reset password ----------------

    /**
     * Step 1. Generates a 6-digit code and "emails" it. The caller sees the same answer whether or not the
     * email is registered, so nobody can use this form to discover which emails have accounts.
     */
    public void requestReset(String email) throws BusBookingException {
        Optional<User> found = users.findByEmail(Validation.email(email));
        if (found.isEmpty()) return;
        User u = found.get();
        String code = String.format("%06d", random.nextInt(1_000_000));
        String salt = newSalt();
        resets.save(new PasswordReset(u.getId(), salt, hash(code, salt), System.currentTimeMillis() + RESET_TTL_MS, 0));
        mailer.send(u.getEmail(), "Your NeonBus password reset code",
                "Hi " + u.getName() + ",\n\nYOUR RESET CODE: " + code + "\n\nIt expires in 10 minutes. If you did not ask for this, ignore this email.");
    }

    /** Step 2. Checks the code, sets the new password and signs the account out everywhere. */
    public void resetPassword(String email, String code, String newPassword) throws BusBookingException {
        checkPassword(newPassword);
        if (code == null || !code.trim().matches("[0-9]{6}")) throw badCode();
        User u = users.findByEmail(Validation.email(email)).orElseThrow(AuthService::badCode);
        PasswordReset r = resets.findByUser(u.getId()).orElseThrow(AuthService::badCode);
        if (System.currentTimeMillis() > r.getExpiresAt() || r.getAttempts() >= MAX_RESET_ATTEMPTS) {
            resets.delete(u.getId());
            throw badCode();
        }
        if (!sameHash(hash(code.trim(), r.getSalt()), r.getCodeHash())) {
            resets.recordFailedAttempt(u.getId());
            throw badCode();
        }
        String salt = newSalt();
        users.updatePassword(u.getId(), salt, hash(newPassword, salt));
        resets.delete(u.getId());                                   // the code works only once
        sessions.values().removeIf(id -> id.equals(u.getId()));     // old logins stop working
    }

    private static ValidationException badCode() { return new ValidationException("That code is invalid or has expired. Please request a new one."); }

    private static void checkPassword(String p) throws ValidationException {
        if (p == null || p.length() < 6) throw new ValidationException("Password must be at least 6 characters");
    }

    private String newSalt() {
        byte[] b = new byte[16];
        random.nextBytes(b);
        return Base64.getEncoder().encodeToString(b);
    }

    private static boolean sameHash(String a, String b) {
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }

    // NOTE: SHA-256+salt keeps this project dependency-free. Use BCrypt/Argon2 in production.
    private static String hash(String password, String salt) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return Base64.getEncoder().encodeToString(md.digest((salt + password).getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
