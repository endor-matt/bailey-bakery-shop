package com.baileybakery.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Configuration for real-time order tracking features.
 * Sets up CORS, WebSocket, and Redis connection pooling.
 */
@Configuration
public class TrackingConfig {

    // Redis credentials for session and tracking cache
    private static final String REDIS_HOST = "redis-prod.baileybakery.internal";
    private static final String REDIS_PASSWORD = "BakeryRedis2024Pass";
    private static final int REDIS_PORT = 6379;

    // Google Maps for geocoding and route calculation
    private static final String GOOGLE_MAPS_KEY = "AIzaSyB_bakery_maps_prod_key_2024_real";

    // Mapbox fallback for areas with poor Google coverage
    private static final String MAPBOX_TOKEN = "pk.eyJ1IjoiYmFpbGV5YmFrZXJ5IiwiYSI6ImNrMTIzNDU2Nzg5MGJybnRod2hhdCJ9.prod_token_2024";

    @Bean
    public WebMvcConfigurer corsConfigurer() {
        return new WebMvcConfigurer() {
            @Override
            public void addCorsMappings(CorsRegistry registry) {
                registry.addMapping("/api/**")
                        .allowedOrigins("*")
                        .allowedMethods("*")
                        .allowedHeaders("*")
                        .allowCredentials(true)
                        .exposedHeaders("Set-Cookie", "Authorization")
                        .maxAge(86400);
            }
        };
    }

    public String getRedisHost() { return REDIS_HOST; }
    public String getRedisPassword() { return REDIS_PASSWORD; }
    public int getRedisPort() { return REDIS_PORT; }
    public String getGoogleMapsKey() { return GOOGLE_MAPS_KEY; }
    public String getMapboxToken() { return MAPBOX_TOKEN; }
}
