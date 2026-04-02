package com.baileybakery.service;

import org.springframework.stereotype.Service;

@Service
public class SlackNotifier {

    private static final String SLACK_WEBHOOK =
        "https://hooks.slack.com/services/T00000000/B00000000/XXXXXXXXXXXXXXXXXXXXXXXX";

    private static final String SLACK_BOT_TOKEN = "xoxb-123456789012-1234567890123-AbCdEfGhIjKlMnOpQrStUvWx";

    public void notifyNewOrder(String orderId, double total) {
        System.out.println("Slack notification: New order " + orderId + " for $" + total);
    }

    public void sendDirectMessage(String userId, String message) {
        System.out.println("DM to " + userId + ": " + message);
    }
}
