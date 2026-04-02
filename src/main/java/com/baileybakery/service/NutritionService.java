package com.baileybakery.service;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class NutritionService {

    private final RestTemplate restTemplate;

    public NutritionService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public String fetchNutritionInfo(String apiEndpoint, String ingredient) {
        String url = apiEndpoint + "/lookup?q=" + ingredient;
        return restTemplate.getForObject(url, String.class);
    }
}
