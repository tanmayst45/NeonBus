package com.busbook.model;

import java.util.List;

public class SeaterBus extends Bus {
    public SeaterBus(String id, String name, String model, String regNo, String dep, double base, int seats,
              double rating, String color, List<String> features, List<Stop> stops) {
        super(id, name, model, regNo, dep, base, seats, rating, color, features, stops);
    }
    @Override public String getType() { return "Seater"; }
    @Override protected double fareMultiplier() { return 1.0; }
    @Override public int[] layout() { return new int[]{2, 2}; }
}
