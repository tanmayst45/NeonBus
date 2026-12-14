package com.busbook.model;

/** One stop on a bus route: the city, a pick-up/drop point inside it, minutes after departure, km from origin. */
public final class Stop {
    private final String city, point;
    private final int offsetMin, km;
    public Stop(String city, int offsetMin, int km, String point) {
        this.city = city; this.offsetMin = offsetMin; this.km = km; this.point = point == null || point.isBlank() ? city : point;
    }
    public String getCity() { return city; }
    public String getPoint() { return point; }
    public int getOffsetMin() { return offsetMin; }
    public int getKm() { return km; }
}
