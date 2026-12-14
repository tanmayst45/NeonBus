package com.busbook.service;

/** Anything that can deliver an email. Swap ConsoleMailer for an SMTP implementation to send real mail. */
public interface Mailer {
    void send(String to, String subject, String body);
}
