package com.busbook.model;

/** A pending password reset: salted hash of the emailed code, expiry time and number of wrong guesses so far. */
public final class PasswordReset {
    private final String userId, salt, codeHash;
    private final long expiresAt;
    private final int attempts;
    public PasswordReset(String userId, String salt, String codeHash, long expiresAt, int attempts) {
        this.userId = userId; this.salt = salt; this.codeHash = codeHash; this.expiresAt = expiresAt; this.attempts = attempts;
    }
    public String getUserId() { return userId; }
    public String getSalt() { return salt; }
    public String getCodeHash() { return codeHash; }
    public long getExpiresAt() { return expiresAt; }
    public int getAttempts() { return attempts; }
}
