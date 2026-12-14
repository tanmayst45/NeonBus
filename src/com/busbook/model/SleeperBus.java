package com.busbook.model;

import java.util.List;

public class SleeperBus extends Bus {
    public SleeperBus(String id, String name, String model, String regNo, String dep, double base, int seats,
              double rating, String color, List<String> features, List<Stop> stops) {
        super(id, name, model, regNo, dep, base, seats, rating, color, features, stops);
    }
    @Override public String getType() { return "Sleeper"; }
    @Override protected double fareMultiplier() { return 1.3; }
    /** First half of the berths are the lower deck (L1..), the rest the upper deck (U1..). */
    @Override public String seatLabel(int n) {
        int half = getTotalSeats() / 2;
        return n <= half ? "L" + n : "U" + (n - half);
    }
    @Override public int[] layout() { return new int[]{1, 2}; }
}
