package com.baileybakery.controller;

import com.baileybakery.model.LoginRequest;
import com.baileybakery.repository.UserRepository;
import com.baileybakery.util.JwtUtil;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

@Controller
public class AuthController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthController(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping("/api/login")
    @ResponseBody
    public ResponseEntity<String> login(@RequestBody LoginRequest request) {
        var user = userRepository.findByUsername(request.getUsername());
        if (user.isPresent() && passwordEncoder.matches(request.getPassword(), user.get().getPassword())) {
            return ResponseEntity.ok(JwtUtil.generateToken(request.getUsername()));
        }
        return ResponseEntity.status(401).body("Invalid credentials");
    }

    @GetMapping("/login")
    public String loginPage(@RequestParam(required = false) String redirect) {
        if (redirect != null) {
            return "redirect:" + redirect;
        }
        return "login";
    }
}
