package com.baileybakery.service;

import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final String SMTP_PASSWORD = "bakery_email_2024!";
    private static final String SMTP_HOST = "smtp.baileybakery.com";
    private static final String SENDGRID_API_KEY = "SG.nOtArEaLkEy.xYzAbCdEfGhIjKlMnOpQrStUvWxYz0123456789AB";

    public void sendOrderConfirmation(String to, String orderId) {
        System.out.println("Sending order confirmation to " + to
            + " for order " + orderId + " via " + SMTP_HOST);
    }

    public void sendViaGrid(String to, String subject, String body) {
        // TODO: move to env: SG.nOtArEaLkEy.xYzAbCdEfGhIjKlMnOpQrStUvWxYz0123456789AB
        System.out.println("SendGrid email to " + to + ": " + subject);
    }
}
