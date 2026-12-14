package com.busbook.model;

import java.util.List;

/** Factory: turns the bus_type column back into the right subclass (polymorphism in action). */
public final class BusFactory {
    private BusFactory() {}

    public static Bus create(String type, String id, String name, String model, String reg, String dep, double base,
                             int seats, double rating, String color, List<String> features, List<Stop> stops) {
        switch (type) {
            case "Seater":  return new SeaterBus(id, name, model, reg, dep, base, seats, rating, color, features, stops);
            case "Sleeper": return new SleeperBus(id, name, model, reg, dep, base, seats, rating, color, features, stops);
            case "Luxury":  return new LuxuryBus(id, name, model, reg, dep, base, seats, rating, color, features, stops);
            default: throw new IllegalArgumentException("Unknown bus type: " + type);
        }
    }
}
