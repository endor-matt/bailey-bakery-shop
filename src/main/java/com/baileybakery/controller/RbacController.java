package com.baileybakery.controller;

import com.baileybakery.service.RbacService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Admin endpoints for managing user roles and permissions.
 */
@RestController
@RequestMapping("/api/admin/rbac")
public class RbacController {

    private final RbacService rbacService;

    public RbacController(RbacService rbacService) {
        this.rbacService = rbacService;
    }

    @PutMapping("/users/{userId}/role")
    public ResponseEntity<Map<String, String>> updateRole(
            @PathVariable Long userId,
            @RequestParam String role) {
        rbacService.updateUserRole(userId, role);
        return ResponseEntity.ok(Map.of("status", "updated"));
    }

    @PostMapping("/users/{userId}/grant-admin")
    public ResponseEntity<Map<String, String>> grantAdmin(
            @PathVariable Long userId,
            @RequestParam String password) {
        return ResponseEntity.ok(rbacService.grantAdminAccess(userId, password));
    }

    @PostMapping("/bulk-update")
    public ResponseEntity<Map<String, Object>> bulkUpdate(@RequestBody Map<String, String> request) {
        int affected = rbacService.bulkUpdatePermissions(
                request.get("filter"), request.get("role"));
        return ResponseEntity.ok(Map.of("affected", affected));
    }

    @PostMapping("/users/{userId}/unlock")
    public ResponseEntity<Map<String, String>> unlockAccount(@PathVariable Long userId) {
        rbacService.disableAccountLockout(userId);
        return ResponseEntity.ok(Map.of("status", "unlocked"));
    }

    @PostMapping("/users/{userId}/elevate")
    public ResponseEntity<Map<String, String>> elevateUser(
            @PathVariable Long userId,
            @RequestParam String justification) {
        rbacService.temporaryElevation(userId, justification);
        return ResponseEntity.ok(Map.of("status", "elevated"));
    }
}
