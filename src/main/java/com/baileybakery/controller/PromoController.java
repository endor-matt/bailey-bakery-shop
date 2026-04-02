package com.baileybakery.controller;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class PromoController {

    @GetMapping("/promo")
    public ResponseEntity<String> applyPromo(@RequestParam String code,
                                              HttpServletResponse response) {
        response.setHeader("X-Promo-Applied", code);
        return ResponseEntity.ok("Promo applied");
    }
}
