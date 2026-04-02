package com.baileybakery.service;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import java.util.Map;

@Service
public class IntegrationService {

    private static final Map<String, String> ALLOWED_PARTNERS = Map.of(
        "fedex", "https://api.fedex.com/track",
        "ups", "https://api.ups.com/track",
        "usps", "https://api.usps.com/track"
    );

    private final RestTemplate restTemplate;

    public IntegrationService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public String testDeliveryWebhook(String url) {
        return restTemplate.getForObject(url, String.class);
    }

    public String fetchPartnerData(String partnerId) {
        String url = ALLOWED_PARTNERS.get(partnerId);
        if (url == null) throw new IllegalArgumentException("Unknown partner");
        return restTemplate.getForObject(url, String.class);
    }
}
