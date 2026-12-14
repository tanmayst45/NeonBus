package com.busbook.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Abstract base class (abstraction + inheritance). Subclasses decide fare multiplier and seat layout
 * (polymorphism). A bus has an ordered list of stops; passengers may ride any stretch between two stops.
 */
public abstract class Bus implements Identifiable {
    private final String id, name, model, regNo, departure, color;
    private final int totalSeats;
    private final double baseFare, rating;
    private final List<String> features;
    private final List<Stop> stops;

    protected Bus(String id, String name, String model, String regNo, String departure, double baseFare,
                  int totalSeats, double rating, String color, List<String> features, List<Stop> stops) {
        this.id = id; this.name = name; this.model = model; this.regNo = regNo; this.departure = departure;
        this.baseFare = baseFare; this.totalSeats = totalSeats; this.rating = rating; this.color = color;
        this.features = List.copyOf(features); this.stops = List.copyOf(stops);
    }

    public abstract String getType();
    protected abstract double fareMultiplier();
    /** {seatsLeftOfAisle, seatsRightOfAisle} */
    public abstract int[] layout();

    /** Human seat label: row number + column letter, e.g. 3A. Sleepers override this (L4 / U7). */
    public String seatLabel(int n) {
        int cols = layout()[0] + layout()[1];
        return ((n - 1) / cols + 1) + String.valueOf((char) ('A' + (n - 1) % cols));
    }
    public List<String> seatLabels() {
        List<String> l = new ArrayList<>();
        for (int n = 1; n <= totalSeats; n++) l.add(seatLabel(n));
        return l;
    }

    /** Seats reserved for women: the first two rows of the main cabin / lower deck. */
    public List<Integer> ladiesSeats() {
        int cols = layout()[0] + layout()[1];
        List<Integer> l = new ArrayList<>();
        for (int n = 1; n <= 2 * cols && n <= totalSeats; n++) l.add(n);
        return l;
    }

    /** Seats directly beside seat n: same row, same side of the aisle. */
    public List<Integer> seatsBeside(int n) {
        int left = layout()[0], cols = left + layout()[1], col = (n - 1) % cols;
        List<Integer> l = new ArrayList<>();
        for (int c = 0; c < cols; c++) {
            int seat = n - col + c;
            if (c != col && (c < left) == (col < left) && seat <= totalSeats) l.add(seat);
        }
        return l;
    }

    /** Position of a city on this route, or -1 (case-insensitive). */
    public int indexOf(String city) {
        if (city == null) return -1;
        for (int i = 0; i < stops.size(); i++) if (stops.get(i).getCity().equalsIgnoreCase(city.trim())) return i;
        return -1;
    }
    public int lastIndex() { return stops.size() - 1; }

    private int depMinutes() { String[] p = departure.split(":"); return Integer.parseInt(p[0]) * 60 + Integer.parseInt(p[1]); }
    /** Minutes since midnight of the ORIGIN day at which the bus is at stop `pos` (can exceed 1440). */
    public int minutesAt(int pos) { return depMinutes() + stops.get(pos).getOffsetMin(); }
    public int dayShift(int pos) { return minutesAt(pos) / 1440; }
    public String clock(int pos) { int m = minutesAt(pos) % 1440; return String.format("%02d:%02d", m / 60, m % 60); }
    public String arrivalLabel(int from, int to) {
        int d = dayShift(to) - dayShift(from);
        return clock(to) + (d > 0 ? " +" + d : "");
    }
    public int durationMin(int from, int to) { return stops.get(to).getOffsetMin() - stops.get(from).getOffsetMin(); }

    /** Fare for riding stop `from` -> stop `to`: proportional to distance, never below Rs 60. */
    public int fare(int from, int to) {
        double share = (double) (stops.get(to).getKm() - stops.get(from).getKm()) / stops.get(lastIndex()).getKm();
        return Math.max(60, (int) Math.round(baseFare * fareMultiplier() * share));
    }

    @Override public String getId() { return id; }
    public String getName() { return name; }
    public String getModel() { return model; }
    public String getRegNo() { return regNo; }
    public String getDeparture() { return departure; }
    public double getBaseFare() { return baseFare; }
    public int getTotalSeats() { return totalSeats; }
    public double getRating() { return rating; }
    public String getColor() { return color; }
    public List<String> getFeatures() { return features; }
    public List<Stop> getStops() { return stops; }
}
