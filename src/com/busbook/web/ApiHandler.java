package com.busbook.web;

import com.busbook.exception.*;
import com.busbook.model.*;
import com.busbook.pdf.TicketPdf;
import com.busbook.service.*;
import com.busbook.util.Json;
import com.sun.net.httpserver.*;
import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/** REST controller. One try/catch/finally funnels every exception into a clean JSON error. */
public class ApiHandler implements HttpHandler {
    private final AuthService auth;
    private final BusService buses;
    private final BookingService bookings;

    public ApiHandler(AuthService auth, BusService buses, BookingService bookings) {
        this.auth = auth; this.buses = buses; this.bookings = bookings;
    }

    @Override public void handle(HttpExchange ex) throws IOException {
        try {
            Object result = route(ex);
            if (result instanceof BinaryResponse) sendBinary(ex, (BinaryResponse) result); else send(ex, 200, result);
        } catch (BusBookingException e) {                       // expected, business errors
            if (e.getCause() != null) e.getCause().printStackTrace();   // log the real JDBC cause, never send it to the client
            send(ex, e.getStatus(), Map.of("error", e.getMessage(), "type", e.getClass().getSimpleName()));
        } catch (Exception e) {                                 // unexpected, never leak internals
            e.printStackTrace();
            send(ex, 500, Map.of("error", "Something went wrong on our side", "type", "InternalError"));
        } finally {
            ex.close();
        }
    }

    private Object route(HttpExchange ex) throws BusBookingException, IOException {
        String method = ex.getRequestMethod();
        String path = ex.getRequestURI().getPath().replaceFirst("^/api", "");
        Map<String, String> q = query(ex.getRequestURI().getRawQuery());

        if (method.equals("POST") && path.equals("/register")) {
            Map<String, Object> b = body(ex);
            User u = auth.register(str(b, "name"), str(b, "email"), str(b, "password"));
            return session(u);
        }
        if (method.equals("POST") && path.equals("/login")) {
            Map<String, Object> b = body(ex);
            return session(auth.login(str(b, "email"), str(b, "password")));
        }
        if (method.equals("POST") && path.equals("/forgot")) {
            auth.requestReset(str(body(ex), "email"));
            return Map.of("message", "If that email is registered, a 6-digit reset code has been generated.");
        }
        if (method.equals("POST") && path.equals("/reset")) {
            Map<String, Object> b = body(ex);
            auth.resetPassword(str(b, "email"), str(b, "code"), str(b, "newPassword"));
            return Map.of("message", "Password updated. You can now sign in with your new password.");
        }
        if (method.equals("GET") && path.equals("/cities")) return buses.cities();
        if (method.equals("GET") && path.equals("/network")) return buses.network();

        User user = user(ex); // everything below needs a valid session

        if (method.equals("GET") && path.equals("/me")) return user.toMap();
        if (method.equals("PUT") && path.equals("/me")) {
            Map<String, Object> b = body(ex);
            return auth.updateProfile(user, str(b, "name"), str(b, "email"), str(b, "phone")).toMap();
        }
        if (method.equals("POST") && path.equals("/me/delete")) {
            auth.deleteAccount(user, str(body(ex), "password"));
            return Map.of("message", "Your account has been deleted.");
        }
        if (method.equals("GET") && path.equals("/buses")) {
            return buses.search(q.get("from"), q.get("to"), q.getOrDefault("date", LocalDate.now().toString()));
        }
        if (method.equals("GET") && path.startsWith("/buses/")) {
            return buses.describe(path.substring(7), q.get("from"), q.get("to"), q.getOrDefault("date", LocalDate.now().toString()));
        }
        if (method.equals("POST") && path.equals("/bookings")) {
            Map<String, Object> b = body(ex);
            try {
                List<Integer> seats = list(b, "seats").stream().map(o -> ((Number) o).intValue()).collect(Collectors.toList());
                List<Passenger> people = new ArrayList<>();
                for (Object o : list(b, "passengers")) {
                    Map<?, ?> m = (Map<?, ?>) o;
                    if (!(m.get("age") instanceof Number)) throw new ValidationException("Passenger age must be a number");
                    people.add(new Passenger(m.get("name") == null ? "" : m.get("name").toString(), ((Number) m.get("age")).intValue(),
                            m.get("gender") == null ? "" : m.get("gender").toString()));
                }
                return bookings.book(user, str(b, "busId"), str(b, "date"), str(b, "from"), str(b, "to"), seats, people,
                        str(b, "contactPhone"), str(b, "contactEmail"),
                        str(b, "pickupPoint"), str(b, "dropPoint")).toMap();
            } catch (ClassCastException e) {
                throw new ValidationException("Seats must be numbers");
            }
        }
        if (method.equals("GET") && path.startsWith("/bookings/") && path.endsWith("/pdf")) {
            Booking bk = bookings.get(user, path.substring(10, path.length() - 4));
            if ("CANCELLED".equals(bk.getStatus())) throw new ValidationException("Cancelled tickets cannot be downloaded");
            return new BinaryResponse(TicketPdf.render(bk), "application/pdf", "NeonBus-Ticket-" + bk.getId() + ".pdf");
        }
        if (method.equals("GET") && path.equals("/bookings"))
            return bookings.forUser(user).stream().map(Booking::toMap).collect(Collectors.toList());
        if (method.equals("DELETE") && path.startsWith("/bookings/"))
            return bookings.cancel(user, path.substring(10)).toMap();

        throw new ResourceNotFoundException("No such endpoint: " + method + " " + path);
    }

    private Map<String, Object> session(User u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("token", auth.openSession(u)); m.put("user", u.toMap());
        return m;
    }

    private User user(HttpExchange ex) throws BusBookingException {
        String h = ex.getRequestHeaders().getFirst("Authorization");
        return auth.authenticate(h != null && h.startsWith("Bearer ") ? h.substring(7) : null);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> body(HttpExchange ex) throws IOException, ValidationException {
        Object o = Json.parse(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
        if (!(o instanceof Map)) throw new ValidationException("Request body must be a JSON object");
        return (Map<String, Object>) o;
    }

    private static String str(Map<String, Object> m, String k) { Object v = m.get(k); return v == null ? null : v.toString(); }

    @SuppressWarnings("unchecked")
    private static List<Object> list(Map<String, Object> m, String k) throws ValidationException {
        Object v = m.get(k);
        if (!(v instanceof List)) throw new ValidationException("'" + k + "' must be a list");
        return (List<Object>) v;
    }

    private static Map<String, String> query(String raw) {
        Map<String, String> m = new HashMap<>();
        if (raw == null) return m;
        for (String p : raw.split("&")) {
            String[] kv = p.split("=", 2);
            m.put(URLDecoder.decode(kv[0], StandardCharsets.UTF_8), kv.length > 1 ? URLDecoder.decode(kv[1], StandardCharsets.UTF_8) : "");
        }
        return m;
    }

    private static void sendBinary(HttpExchange ex, BinaryResponse r) throws IOException {
        ex.getResponseHeaders().set("Content-Type", r.contentType);
        ex.getResponseHeaders().set("Content-Disposition", "attachment; filename=\"" + r.filename + "\"");
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        ex.sendResponseHeaders(200, r.data.length);
        ex.getResponseBody().write(r.data);
    }

    private static void send(HttpExchange ex, int status, Object payload) throws IOException {
        byte[] data = Json.stringify(payload).getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.sendResponseHeaders(status, data.length);
        ex.getResponseBody().write(data);
    }
}
