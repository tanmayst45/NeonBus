package com.busbook.pdf;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** A tiny dependency-free PDF writer: one landscape A4 page, rectangles, lines, circles and standard fonts. */
final class PdfCanvas {
    static final int W = 842, H = 595;
    static final String HELV = "/F1", HELV_B = "/F2", TIMES = "/F3", MONO = "/F4", MONO_B = "/F5";
    private final StringBuilder c = new StringBuilder();

    private static String col(int rgb) { return String.format(Locale.ROOT, "%.3f %.3f %.3f", ((rgb >> 16) & 255) / 255.0, ((rgb >> 8) & 255) / 255.0, (rgb & 255) / 255.0); }
    private static String n(double v) { return String.format(Locale.ROOT, "%.2f", v); }

    /** Coordinates are measured from the TOP-left of the page, like a web page. */
    void fillRect(double x, double top, double w, double h, int rgb) {
        c.append(col(rgb)).append(" rg ").append(n(x)).append(' ').append(n(H - top - h)).append(' ').append(n(w)).append(' ').append(n(h)).append(" re f\n");
    }
    void strokeRect(double x, double top, double w, double h, int rgb, double lw) {
        c.append(col(rgb)).append(" RG ").append(n(lw)).append(" w ").append(n(x)).append(' ').append(n(H - top - h)).append(' ').append(n(w)).append(' ').append(n(h)).append(" re S\n");
    }
    void line(double x1, double t1, double x2, double t2, int rgb, double lw, boolean dashed) {
        c.append("q ").append(col(rgb)).append(" RG ").append(n(lw)).append(" w ").append(dashed ? "[4 3] 0 d " : "")
         .append(n(x1)).append(' ').append(n(H - t1)).append(" m ").append(n(x2)).append(' ').append(n(H - t2)).append(" l S Q\n");
    }
    void circle(double cx, double top, double r, int rgb) {
        double y = H - top, k = 0.5523 * r;
        c.append(col(rgb)).append(" rg ").append(n(cx + r)).append(' ').append(n(y)).append(" m ")
         .append(n(cx + r)).append(' ').append(n(y + k)).append(' ').append(n(cx + k)).append(' ').append(n(y + r)).append(' ').append(n(cx)).append(' ').append(n(y + r)).append(" c ")
         .append(n(cx - k)).append(' ').append(n(y + r)).append(' ').append(n(cx - r)).append(' ').append(n(y + k)).append(' ').append(n(cx - r)).append(' ').append(n(y)).append(" c ")
         .append(n(cx - r)).append(' ').append(n(y - k)).append(' ').append(n(cx - k)).append(' ').append(n(y - r)).append(' ').append(n(cx)).append(' ').append(n(y - r)).append(" c ")
         .append(n(cx + k)).append(' ').append(n(y - r)).append(' ').append(n(cx + r)).append(' ').append(n(y - k)).append(' ').append(n(cx + r)).append(' ').append(n(y)).append(" c f\n");
    }
    /** `baseline` is the distance of the text baseline from the top of the page. */
    void text(double x, double baseline, String s, String font, double size, int rgb) {
        c.append("BT ").append(col(rgb)).append(" rg ").append(font).append(' ').append(n(size)).append(" Tf ").append(n(x)).append(' ').append(n(H - baseline)).append(" Td (")
         .append(escape(s)).append(") Tj ET\n");
    }
    void centered(double cx, double baseline, String s, String font, double size, int rgb) { text(cx - width(s, font, size) / 2, baseline, s, font, size, rgb); }

    /** Approximate text width (the standard PDF fonts have no metrics file here). */
    static double width(String s, String font, double size) {
        if (font.equals(MONO) || font.equals(MONO_B)) return s.length() * size * 0.6;
        double w = 0;
        for (char ch : s.toCharArray()) {
            double f;
            if ("iIl.,:;'|!".indexOf(ch) >= 0) f = .27; else if ("mwMW".indexOf(ch) >= 0) f = .85;
            else if (Character.isUpperCase(ch)) f = .68; else if (Character.isDigit(ch)) f = .556; else if (ch == ' ') f = .28; else f = .5;
            w += f;
        }
        return w * size * (font.equals(HELV_B) ? 1.07 : font.equals(TIMES) ? .95 : 1.0);
    }
    static String fit(String s, String font, double size, double maxW) {
        if (width(s, font, size) <= maxW) return s;
        while (s.length() > 1 && width(s + "...", font, size) > maxW) s = s.substring(0, s.length() - 1);
        return s + "...";
    }

    private static String escape(String s) {
        StringBuilder o = new StringBuilder();
        for (char ch : s.replace("\u20B9", "Rs. ").replace("\u2192", "->").toCharArray()) {
            if (ch == '(' || ch == ')' || ch == '\\') o.append('\\').append(ch);
            else if (ch < 32 || ch > 255) o.append('?');
            else o.append(ch);
        }
        return o.toString();
    }

    byte[] build() {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        List<Integer> off = new ArrayList<>();
        byte[] content = c.toString().getBytes(StandardCharsets.ISO_8859_1);
        w(o, "%PDF-1.4\n");
        obj(o, off, 1, "<< /Type /Catalog /Pages 2 0 R >>");
        obj(o, off, 2, "<< /Type /Pages /Kids [3 0 R] /Count 1 >>");
        obj(o, off, 3, "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 " + W + " " + H + "] /Resources << /Font << /F1 4 0 R /F2 5 0 R /F3 6 0 R /F4 7 0 R /F5 8 0 R >> >> /Contents 9 0 R >>");
        String[] fonts = {"Helvetica", "Helvetica-Bold", "Times-Roman", "Courier", "Courier-Bold"};
        for (int i = 0; i < fonts.length; i++)
            obj(o, off, 4 + i, "<< /Type /Font /Subtype /Type1 /BaseFont /" + fonts[i] + " /Encoding /WinAnsiEncoding >>");
        off.add(o.size());
        w(o, "9 0 obj\n<< /Length " + content.length + " >>\nstream\n");
        o.write(content, 0, content.length);
        w(o, "\nendstream\nendobj\n");
        int xref = o.size();
        w(o, "xref\n0 10\n0000000000 65535 f \n");
        for (int p : off) w(o, String.format(Locale.ROOT, "%010d 00000 n \n", p));
        w(o, "trailer\n<< /Size 10 /Root 1 0 R >>\nstartxref\n" + xref + "\n%%EOF\n");
        return o.toByteArray();
    }
    private static void obj(ByteArrayOutputStream o, List<Integer> off, int n, String body) { off.add(o.size()); w(o, n + " 0 obj\n" + body + "\nendobj\n"); }
    private static void w(ByteArrayOutputStream o, String s) { byte[] b = s.getBytes(StandardCharsets.ISO_8859_1); o.write(b, 0, b.length); }
}
