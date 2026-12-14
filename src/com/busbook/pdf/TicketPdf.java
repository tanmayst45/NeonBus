package com.busbook.pdf;

import com.busbook.model.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.stream.Collectors;

/** Draws a confirmed booking as a one-page landscape PDF e-ticket. */
public final class TicketPdf {
    private TicketPdf() {}
    private static final int PAPER = 0xebe4d3, CARD = 0xf6f1e4, INK = 0x14130f, MUT = 0x766f60, RED = 0xe2432a, MUS = 0xe3a92b, GREEN = 0x2f7a57, WHITE = 0xf6f1e4;

    private static String category(Bus b) {
        switch (b.getType()) { case "Luxury": return "Premium Seater 2+1"; case "Sleeper": return "A/C Sleeper 1+2"; default: return "A/C Seater 2+2"; }
    }

    public static byte[] render(Booking bk) {
        Bus bus = bk.getBus();
        Stop a = bus.getStops().get(bk.getFromPos()), z = bus.getStops().get(bk.getToPos());
        String seats = bk.getSeats().stream().map(bus::seatLabel).collect(Collectors.joining(", "));
        String date = LocalDate.parse(bk.getDate()).format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH));
        String booked = bk.getCreatedAt().atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.ENGLISH));
        int mins = bus.durationMin(bk.getFromPos(), bk.getToPos());
        String duration = (mins / 60) + "h" + (mins % 60 > 0 ? " " + (mins % 60) + "m" : "");

        PdfCanvas p = new PdfCanvas();
        p.fillRect(0, 0, 842, 595, PAPER);
        p.fillRect(46, 54, 762, 499, INK);                    // hard print-style shadow
        p.fillRect(40, 48, 762, 499, CARD);
        p.strokeRect(40, 48, 762, 499, INK, 1.5);
        p.fillRect(40, 48, 762, 40, INK);
        p.text(62, 73, "NEON\u00B7BUS", PdfCanvas.HELV_B, 13, WHITE);
        p.text(150, 73, "E-TICKET", PdfCanvas.MONO, 9, 0xa79f8a);
        p.text(425, 73, "PNR " + bk.getId(), PdfCanvas.MONO_B, 13, MUS);
        p.text(690, 73, bk.getStatus(), PdfCanvas.MONO_B, 11, 0x6fd3a0);

        // route
        double size = 40;
        while (size > 20 && (PdfCanvas.width(a.getCity(), PdfCanvas.TIMES, size) > 250 || PdfCanvas.width(z.getCity(), PdfCanvas.TIMES, size) > 200)) size -= 2;
        double toX = 384;
        p.text(68, 118, "FROM", PdfCanvas.MONO, 8, MUT);
        p.text(68, 118 + size * 0.9, a.getCity(), PdfCanvas.TIMES, size, INK);
        p.text(68, 186, bus.clock(bk.getFromPos()), PdfCanvas.MONO_B, 18, INK);
        p.text(68, 203, PdfCanvas.fit(bk.getFromPoint(), PdfCanvas.HELV, 9.5, 250), PdfCanvas.HELV, 9.5, MUT);
        p.text(toX, 118, "TO", PdfCanvas.MONO, 8, MUT);
        p.text(toX, 118 + size * 0.9, z.getCity(), PdfCanvas.TIMES, size, INK);
        p.text(toX, 186, bus.arrivalLabel(bk.getFromPos(), bk.getToPos()), PdfCanvas.MONO_B, 18, INK);
        p.text(toX, 203, PdfCanvas.fit(bk.getToPoint(), PdfCanvas.HELV, 9.5, 200), PdfCanvas.HELV, 9.5, MUT);
        double ax1 = 68 + PdfCanvas.width(a.getCity(), PdfCanvas.TIMES, size) + 14, ax2 = toX - 12, ay = 118 + size * 0.9 - size * 0.3;
        if (ax2 - ax1 > 24) {
            p.line(ax1, ay, ax2, ay, INK, 1.5, false);
            p.line(ax2 - 6, ay - 4, ax2, ay, INK, 1.5, false);
            p.line(ax2 - 6, ay + 4, ax2, ay, INK, 1.5, false);
            p.centered((ax1 + ax2) / 2, ay - 8, duration, PdfCanvas.MONO, 8.5, MUT);
        }
        p.line(68, 222, 584, 222, INK, 1, true);

        // details
        String[][] g = {
            {"DATE OF JOURNEY", date, "H"}, {"COACH", bus.getName(), "H"}, {"CATEGORY", category(bus), "H"},
            {"BUS MODEL", bus.getModel(), "H"}, {"REGISTRATION NO.", bus.getRegNo(), "M"}, {"SEATS", seats, "H"}};
        double[] gx = {68, 248, 428};
        for (int i = 0; i < 6; i++) {
            double x = gx[i % 3], top = i < 3 ? 246 : 292;
            p.text(x, top, g[i][0], PdfCanvas.MONO, 7.5, MUT);
            p.text(x, top + 16, PdfCanvas.fit(g[i][1], g[i][2].equals("M") ? PdfCanvas.MONO_B : PdfCanvas.HELV_B, 11, 168),
                    g[i][2].equals("M") ? PdfCanvas.MONO_B : PdfCanvas.HELV_B, 11, INK);
        }
        p.text(68, 334, "BOARDING POINT", PdfCanvas.MONO, 7.5, MUT);
        p.text(68, 350, PdfCanvas.fit(bk.getFromPoint() + ", " + a.getCity(), PdfCanvas.HELV_B, 11, 250), PdfCanvas.HELV_B, 11, INK);
        p.text(330, 334, "DROPPING POINT", PdfCanvas.MONO, 7.5, MUT);
        p.text(330, 350, PdfCanvas.fit(bk.getToPoint() + ", " + z.getCity(), PdfCanvas.HELV_B, 11, 254), PdfCanvas.HELV_B, 11, INK);

        // passengers
        p.text(68, 380, "PASSENGER", PdfCanvas.MONO, 7.5, MUT);
        p.text(300, 380, "AGE / GENDER", PdfCanvas.MONO, 7.5, MUT);
        p.text(440, 380, "SEAT", PdfCanvas.MONO, 7.5, MUT);
        p.line(68, 386, 584, 386, INK, 1, false);
        for (int i = 0; i < Math.min(6, bk.getPassengers().size()); i++) {
            Passenger pa = bk.getPassengers().get(i);
            double top = 406 + i * 18;
            p.text(68, top, PdfCanvas.fit(pa.getName(), PdfCanvas.HELV_B, 11, 220), PdfCanvas.HELV_B, 11, INK);
            p.text(300, top, pa.getAge() + " / " + pa.getGender(), PdfCanvas.HELV, 11, INK);
            p.text(440, top, bus.seatLabel(bk.getSeats().get(i)), PdfCanvas.MONO_B, 11, RED);
            p.line(68, top + 6, 584, top + 6, 0xd9d1bd, .6, false);
        }

        // footer
        p.fillRect(40, 517, 762, 30, MUS);
        p.line(40, 517, 802, 517, INK, 1.2, false);
        p.text(68, 536, "+91 " + bk.getContactPhone() + "  |  " + PdfCanvas.fit(bk.getContactEmail(), PdfCanvas.MONO, 8.5, 260), PdfCanvas.MONO, 8.5, INK);
        p.text(420, 536, "Carry a valid photo ID", PdfCanvas.MONO, 8.5, INK);
        p.text(580, 536, "Booked " + booked, PdfCanvas.MONO, 8.5, INK);

        // stub
        p.fillRect(612, 88, 190, 429, PAPER);
        p.line(612, 88, 612, 517, INK, 1.5, true);
        p.circle(612, 88, 10, PAPER); p.circle(612, 517, 10, PAPER);
        double cx = 707;
        p.centered(cx, 124, "FARE PAID", PdfCanvas.MONO, 8, MUT);
        p.centered(cx, 164, "Rs. " + bk.getAmount(), PdfCanvas.TIMES, 34, INK);
        p.centered(cx, 205, "SEATS", PdfCanvas.MONO, 8, MUT);
        String[] words = seats.split(", ");
        StringBuilder row = new StringBuilder(); double t = 224;
        for (String wd : words) {
            if (row.length() + wd.length() + 2 > 14) { p.centered(cx, t, row.toString(), PdfCanvas.MONO_B, 13, RED); t += 17; row.setLength(0); }
            row.append(row.length() > 0 ? ", " : "").append(wd);
        }
        if (row.length() > 0) { p.centered(cx, t, row.toString(), PdfCanvas.MONO_B, 13, RED); t += 17; }
        // barcode from the PNR (same idea as the on-screen ticket)
        long h = 0; double x = 627, base = Math.max(t + 20, 280);
        String id = bk.getId();
        for (int i = 0; i < 40 && x < 784; i++) {
            h = (h * 31 + id.charAt(i % id.length()) + i * 7L) & 0xFFFFFFFFL;
            double bw = 1 + (h % 3), bh = 30 + (h % 28);
            p.fillRect(x, base + 60 - bh, bw, bh, INK);
            x += bw + 2;
        }
        p.centered(cx, base + 78, "SHOW AT BOARDING", PdfCanvas.MONO, 7.5, MUT);
        p.centered(cx, base + 112, "PNR", PdfCanvas.MONO, 8, MUT);
        p.centered(cx, base + 130, bk.getId(), PdfCanvas.MONO_B, 14, INK);
        p.strokeRect(cx - 52, base + 144, 104, 24, GREEN, 1.5);
        p.centered(cx, base + 160, bk.getStatus(), PdfCanvas.MONO_B, 11, GREEN);
        return p.build();
    }
}
