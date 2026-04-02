package com.baileybakery.service;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import org.springframework.stereotype.Service;

@Service
public class OrderDetailService {

    private final Gson gson = new Gson();

    public <T> T parseOrderDetails(String json, Class<T> clazz) {
        return gson.fromJson(json, clazz);
    }

    public JsonObject parseRawOrder(String json) {
        return gson.fromJson(json, JsonObject.class);
    }

    public String toJson(Object order) {
        return gson.toJson(order);
    }
}
