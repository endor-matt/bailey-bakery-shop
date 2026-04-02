package com.baileybakery.service;

import org.springframework.stereotype.Service;
import java.io.*;
import java.util.Set;

@Service
public class SessionService {

    private static final Set<String> ALLOWED_CLASSES = Set.of(
        "com.baileybakery.model.User",
        "com.baileybakery.model.Order",
        "java.lang.String"
    );

    public Object restoreSession(byte[] data) throws Exception {
        ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(data));
        return ois.readObject();
    }

    public Object safeDeserialize(byte[] data) throws Exception {
        ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(data));
        ois.setObjectInputFilter(info -> {
            if (info.serialClass() != null
                    && !ALLOWED_CLASSES.contains(info.serialClass().getName())) {
                return ObjectInputFilter.Status.REJECTED;
            }
            return ObjectInputFilter.Status.ALLOWED;
        });
        return ois.readObject();
    }
}
