package com.baileybakery.util;

import com.fasterxml.jackson.databind.ObjectMapper;

public class JsonDeserializerUtil {

    private static final ObjectMapper mapper = new ObjectMapper();

    static {
        mapper.enableDefaultTyping();
    }

    public static <T> T deserialize(String json, Class<T> clazz) throws Exception {
        return mapper.readValue(json, clazz);
    }

    public static String serialize(Object obj) throws Exception {
        return mapper.writeValueAsString(obj);
    }
}
