package com.busbook.service;

import com.busbook.exception.*;
import com.busbook.model.*;
import com.busbook.repo.*;
import com.busbook.util.Validation;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

public class BusService {
    private final BusRepository buses;
    private final BookingRepository bookings;

    public BusService(BusRepository buses, BookingRepository bookings) { this.buses = buses; this.bookings = bookings; }

    public Bus find(String id) throws BusBookingException {
        return buses.findById(id).orElseThrow(() -> new ResourceNotFoundException("Bus not found: " + id));
    }

    public List<String> cities() throws BusBookingException { return buses.cities(); }

    /** Every route as a list of city names (used to draw the network map). */
    public List<List<String>> network() throws BusBookingException {
        List<List<String>> out = new ArrayList<>();
        for (Bus b : buses.findAll()) out.add(b.getStops().stream().map(Stop::getCity).collect(Collectors.toList()));
        return out;
    }

    private static boolean blank(String s) { return s == null || s.isBlank(); }

    /** Resolves a boarding/drop stretch on a bus. Blank from = route start, blank to = route end. */
    public int[] segment(Bus b, String from, String to) throws ValidationException {
        int i = blank(from) ? 0 : b.indexOf(from), j = blank(to) ? b.lastIndex() : b.indexOf(to);
        if (i < 0 || j < 0 || i >= j) throw new ValidationException("This bus does not run from that city to that city");
        return new int[]{i, j};
    }

    /**
     * A bus matches if BOTH cities are on its route in the right order. A Mumbai -> Bengaluru coach
     * therefore shows up for Mumbai -> Pune (it picks up in Mumbai and drops in Pune).
     */
    public List<Map<String, Object>> search(String from, String to, String date) throws BusBookingException {
        LocalDate boarding = Validation.travelDate(date);
        if (!blank(from) && !blank(to) && from.trim().equalsIgnoreCase(to.trim()))
            throw new ValidationException("Pick two different cities");
        List<int[]> seg = new ArrayList<>();
        List<Bus> hits = new ArrayList<>();
        for (Bus b : buses.findAll()) {
            int i = blank(from) ? 0 : b.indexOf(from), j = blank(to) ? b.lastIndex() : b.indexOf(to);
            if (i < 0 || j < 0 || i >= j) continue;
            hits.add(b); seg.add(new int[]{i, j});
        }
        Integer[] order = new Integer[hits.size()];
        for (int k = 0; k < order.length; k++) order[k] = k;
        Arrays.sort(order, Comparator.comparingInt(k -> hits.get(k).minutesAt(seg.get(k)[0]) % 1440));
        List<Map<String, Object>> out = new ArrayList<>();
        for (int k : order) out.add(describe(hits.get(k), seg.get(k)[0], seg.get(k)[1], boarding));
        return out;
    }

    public Map<String, Object> describe(String busId, String from, String to, String date) throws BusBookingException {
        Bus b = find(busId);
        int[] s = segment(b, from, to);
        return describe(b, s[0], s[1], Validation.travelDate(date));
    }

    private Map<String, Object> describe(Bus b, int i, int j, LocalDate boarding) throws BusBookingException {
        Map<Integer, String> by = bookings.bookedSeats(b.getId(), boarding.minusDays(b.dayShift(i)), i, j);
        List<Integer> booked = new ArrayList<>(by.keySet());
        List<Object> stops = new ArrayList<>();
        for (int k = 0; k < b.getStops().size(); k++) {
            Map<String, Object> s = new LinkedHashMap<>();
            s.put("pos", k); s.put("city", b.getStops().get(k).getCity()); s.put("point", b.getStops().get(k).getPoint());
            s.put("time", b.clock(k)); s.put("km", b.getStops().get(k).getKm());
            s.put("points", CityPoints.of(b.getStops().get(k)));
            stops.add(s);
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", b.getId()); m.put("name", b.getName()); m.put("model", b.getModel());
        m.put("regNo", b.getRegNo()); m.put("type", b.getType()); m.put("color", b.getColor());
        m.put("from", b.getStops().get(i).getCity()); m.put("to", b.getStops().get(j).getCity());
        m.put("fromPos", i); m.put("toPos", j); m.put("stops", stops);
        m.put("date", boarding.toString());
        m.put("departure", b.clock(i)); m.put("arrival", b.arrivalLabel(i, j));
        m.put("durationMin", b.durationMin(i, j)); m.put("fare", b.fare(i, j));
        m.put("totalSeats", b.getTotalSeats()); m.put("seatsLeft", b.getTotalSeats() - booked.size());
        int[] lay = b.layout();
        m.put("layout", List.of(lay[0], lay[1]));
        m.put("labels", b.seatLabels()); m.put("features", b.getFeatures()); m.put("rating", b.getRating()); m.put("booked", booked); m.put("bookedBy", by); m.put("ladies", b.ladiesSeats());
        return m;
    }
}
