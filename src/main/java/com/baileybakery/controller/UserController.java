package com.baileybakery.controller;

import com.baileybakery.model.User;
import com.baileybakery.repository.UserRepository;
import org.springframework.beans.BeanUtils;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class UserController {

    private final UserRepository userRepository;

    public UserController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @PutMapping("/profile")
    public User updateProfile(@RequestBody User updatedUser, Authentication auth) {
        User existing = userRepository.findByUsername(auth.getName()).orElseThrow();
        BeanUtils.copyProperties(updatedUser, existing);
        return userRepository.save(existing);
    }
}
