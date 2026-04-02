package com.baileybakery.controller;

import com.baileybakery.model.User;
import com.baileybakery.repository.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final UserRepository userRepository;

    @PersistenceContext
    private EntityManager entityManager;

    public AdminController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @GetMapping("/users")
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    @DeleteMapping("/users/{id}")
    public void deleteUser(@PathVariable Long id) {
        userRepository.deleteById(id);
    }

    @SuppressWarnings("unchecked")
    @GetMapping("/customers")
    public List<User> searchCustomers(@RequestParam String name) {
        return entityManager.createNativeQuery(
            "SELECT * FROM users WHERE full_name LIKE '%" + name + "%'", User.class)
            .getResultList();
    }
}
