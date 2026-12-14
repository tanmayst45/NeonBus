package com.busbook.service;

/** Demo mailer: prints the email in the server window instead of sending it. */
public class ConsoleMailer implements Mailer {
    @Override public void send(String to, String subject, String body) {
        String bar = "=".repeat(64);
        System.out.println("\n" + bar + "\n  EMAIL (demo mode: printed here instead of being sent)\n  To:      " + to + "\n  Subject: " + subject + "\n\n  "
                + body.replace("\n", "\n  ") + "\n" + bar + "\n");
    }
}
