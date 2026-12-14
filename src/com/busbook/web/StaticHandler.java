package com.busbook.web;

import com.sun.net.httpserver.*;
import java.io.*;
import java.nio.file.*;
import java.util.Map;

/** Serves the front-end from the /web folder. try-with-resources guarantees streams are closed. */
public class StaticHandler implements HttpHandler {
    private static final Map<String, String> MIME = Map.of(
            "html", "text/html; charset=utf-8", "css", "text/css", "js", "application/javascript",
            "svg", "image/svg+xml", "png", "image/png", "jpg", "image/jpeg", "jpeg", "image/jpeg", "webp", "image/webp", "ico", "image/x-icon");
    private final Path root;

    public StaticHandler(Path root) { this.root = root.toAbsolutePath().normalize(); }

    @Override public void handle(HttpExchange ex) throws IOException {
        String p = ex.getRequestURI().getPath();
        Path file = root.resolve(p.equals("/") ? "index.html" : p.substring(1)).normalize();
        try (OutputStream out = ex.getResponseBody()) {
            if (!file.startsWith(root) || !Files.isRegularFile(file)) {   // blocks ../ path traversal
                byte[] nf = "404 - road closed".getBytes();
                ex.sendResponseHeaders(404, nf.length);
                out.write(nf);
                return;
            }
            String name = file.getFileName().toString();
            ex.getResponseHeaders().set("Content-Type", MIME.getOrDefault(name.substring(name.lastIndexOf('.') + 1), "application/octet-stream"));
            byte[] data = Files.readAllBytes(file);
            ex.sendResponseHeaders(200, data.length);
            out.write(data);
        }
    }
}
