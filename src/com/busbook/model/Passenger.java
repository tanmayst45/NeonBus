package com.busbook.model;

import java.util.LinkedHashMap;
import java.util.Map;

/** Immutable value object: one traveller on one seat. */
public final class Passenger {
    private final String name, gender;
    private final int age;
    public Passenger(String name, int age, String gender) {
        this.name = name == null ? "" : name.trim(); this.age = age;
        this.gender = gender == null || gender.isBlank() ? "" : gender.trim().substring(0, 1).toUpperCase();
    }
    public String getName() { return name; }
    public int getAge() { return age; }
    public String getGender() { return gender; }
    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("name", name); m.put("age", age); m.put("gender", gender);
        return m;
    }
}
