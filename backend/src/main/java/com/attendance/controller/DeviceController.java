package com.attendance.controller;

import com.attendance.service.DeviceService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/device")
@RequiredArgsConstructor
public class DeviceController {

    private final DeviceService deviceService;

    /**
     * POST /api/device/request-reset
     * Employee-facing: request device reset after login.
     * Body: { "empId": "EMP001", "reason": "Got a new laptop" }
     */
    @PostMapping("/request-reset")
    public ResponseEntity<Map<String, Object>> requestReset(@RequestBody Map<String, String> body) {
        Map<String, Object> response = new LinkedHashMap<>();
        try {
            deviceService.requestReset(
                    body.getOrDefault("empId", "").trim().toUpperCase(),
                    body.getOrDefault("reason", "No reason provided")
            );
            response.put("success", true);
            response.put("message", "Reset request submitted. Admin will review and approve it. You'll be notified.");
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * GET /api/device/info?empId=EMP001
     * Returns device info for an employee (admin or self-check).
     */
    @GetMapping("/info")
    public ResponseEntity<?> info(@RequestParam String empId) {
        return ResponseEntity.ok(deviceService.getDeviceInfo(empId.trim().toUpperCase()));
    }

    // ── Admin endpoints ──────────────────────────────────────────────────

    /** GET /api/device/pending-resets */
    @GetMapping("/pending-resets")
    public ResponseEntity<?> pendingResets() {
        return ResponseEntity.ok(deviceService.getPendingResets());
    }

    /**
     * POST /api/device/approve-reset
     * Admin approves a pending device reset.
     * Body: { "empId": "EMP001" }
     */
    @PostMapping("/approve-reset")
    public ResponseEntity<Map<String, Object>> approveReset(@RequestBody Map<String, String> body) {
        Map<String, Object> response = new LinkedHashMap<>();
        try {
            deviceService.approveReset(body.getOrDefault("empId", "").trim().toUpperCase());
            response.put("success", true);
            response.put("message", "Device reset approved. Employee can re-register on next attendance mark.");
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * POST /api/device/admin-reset
     * Admin force-resets any employee's device (no request needed).
     * Body: { "empId": "EMP001" }
     */
    @PostMapping("/admin-reset")
    public ResponseEntity<Map<String, Object>> adminReset(@RequestBody Map<String, String> body) {
        Map<String, Object> response = new LinkedHashMap<>();
        try {
            deviceService.adminForceReset(body.getOrDefault("empId", "").trim().toUpperCase());
            response.put("success", true);
            response.put("message", "Device reset complete. Employee can register new device on next attendance mark.");
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }
}
