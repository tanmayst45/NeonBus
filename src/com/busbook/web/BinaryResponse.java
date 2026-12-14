package com.busbook.web;

/** A file download returned by the API (for example the PDF ticket). */
public final class BinaryResponse {
    final byte[] data; final String contentType, filename;
    public BinaryResponse(byte[] data, String contentType, String filename) { this.data = data; this.contentType = contentType; this.filename = filename; }
}
