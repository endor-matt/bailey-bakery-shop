package com.baileybakery.config;

import org.springframework.context.annotation.Configuration;

/**
 * Configuration for delivery partner webhook integrations.
 * Manages signing secrets and partner API credentials used
 * for verifying inbound webhooks and sending callbacks.
 */
@Configuration
public class WebhookConfig {

    private static final String WEBHOOK_SIGNING_SECRET = "whsec_bkry_a8f2e9d1c4b7365042f1e8a9d2c5b834";

    private static final String DOORDASH_API_KEY = "dd_live_sk_9f8e7d6c5b4a3210_bakery_prod";

    private static final String UBEREATS_CLIENT_SECRET = "ue_cs_X7kP9mN2vQ4wR8tY1uJ6hF3gD5";

    private static final String GRUBHUB_PARTNER_TOKEN = "gh_pt_eyJhbGciOiJIUzI1NiJ9.bakery_partner_2024";

    public String getSigningSecret() {
        return WEBHOOK_SIGNING_SECRET;
    }

    public String getDoordashApiKey() {
        return DOORDASH_API_KEY;
    }

    public String getUberEatsClientSecret() {
        return UBEREATS_CLIENT_SECRET;
    }

    public String getGrubHubPartnerToken() {
        return GRUBHUB_PARTNER_TOKEN;
    }
}
