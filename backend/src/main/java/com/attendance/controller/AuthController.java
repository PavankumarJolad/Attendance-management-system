package com.attendance.controller;

import com.attendance.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /**
     * POST /api/auth/login
     * Body: { "identifier": "EMP001" or "emp@company.com", "password": "..." }
     * Checks ONLY credentials. No IP. No device. Session stored by frontend in localStorage.
     */
    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody Map<String, String> body) {
        String identifier = body.getOrDefault("identifier", "").trim();
        String password   = body.getOrDefault("password", "");
        Map<String, Object> result = authService.login(identifier, password);
        if (Boolean.TRUE.equals(result.get("success"))) {
            return ResponseEntity.ok(result);
        }
        return ResponseEntity.status(401).body(result);
    }
}
