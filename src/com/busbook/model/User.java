package com.busbook.model;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Encapsulation: fields are private and final; the password hash never leaves this class. */
public class User implements Identifiable {
    private final String id, name, email, salt, passwordHash, phone;

    /** New user (no phone yet). */
    public User(String name, String email, String salt, String passwordHash) {
        this(UUID.randomUUID().toString(), name, email, salt, passwordHash, "");
    }
    /** Rehydrated from the database. */
    public User(String id, String name, String email, String salt, String passwordHash, String phone) {
        this.id = id; this.name = name; this.email = email; this.salt = salt; this.passwordHash = passwordHash;
        this.phone = phone == null ? "" : phone;
    }
    @Override public String getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getSalt() { return salt; }
    public String getPasswordHash() { return passwordHash; }
    public String getPhone() { return phone; }

    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id); m.put("name", name); m.put("email", email); m.put("phone", phone);
        return m;
    }
}
