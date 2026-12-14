package com.busbook.model;

import java.util.List;

public class LuxuryBus extends Bus {
    public LuxuryBus(String id, String name, String model, String regNo, String dep, double base, int seats,
              double rating, String color, List<String> features, List<Stop> stops) {
        super(id, name, model, regNo, dep, base, seats, rating, color, features, stops);
    }
    @Override public String getType() { return "Luxury"; }
    @Override protected double fareMultiplier() { return 1.6; }
    @Override public int[] layout() { return new int[]{2, 1}; }
}
