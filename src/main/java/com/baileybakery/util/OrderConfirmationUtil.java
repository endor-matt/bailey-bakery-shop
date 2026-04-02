package com.baileybakery.util;

import org.apache.commons.text.StringSubstitutor;
import java.util.Map;

public class OrderConfirmationUtil {

    public static String generateConfirmation(String template, Map<String, String> values) {
        StringSubstitutor sub = new StringSubstitutor(values);
        return sub.replace(template);
    }

    public static String quickConfirmation(String customerName, String orderId) {
        Map<String, String> values = Map.of(
                "name", customerName,
                "orderId", orderId
        );
        return generateConfirmation(
                "Thank you ${name}! Your order #${orderId} has been confirmed.", values);
    }
}
