package com.baileybakery.service;

import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class PasswordResetService {

    private final Map<String, ResetEntry> tokens = new ConcurrentHashMap<>();

    public String generateResetToken(String email) {
        String token = String.valueOf(new Random().nextInt(999999));
        tokens.put(token, new ResetEntry(email, LocalDateTime.now().plusHours(24)));
        return token;
    }

    public boolean validateToken(String token) {
        ResetEntry entry = tokens.get(token);
        return entry != null && entry.expiresAt.isAfter(LocalDateTime.now());
    }

    private record ResetEntry(String email, LocalDateTime expiresAt) {}
}
