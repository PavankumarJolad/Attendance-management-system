package com.attendance.controller;

import com.attendance.service.AttendanceService;
import com.attendance.service.DeviceService;
import com.attendance.service.IpValidationService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/attendance")
@RequiredArgsConstructor
public class AttendanceController {

    private final AttendanceService  attendanceService;
    private final DeviceService      deviceService;
    private final IpValidationService ipValidationService;

    /**
     * POST /api/attendance/mark-login
     * This is the ONLY protected action that checks IP + device.
     *
     * Body: {
     *   "empId": "EMP001",
     *   "loginType": "OFFICE" | "WFH",
     *   "fingerprint": "abc123...",
     *   "deviceInfo": "Chrome 120 / Windows 11 / 1920x1080"
     * }
     *
     * Flow:
     *  1. Session assumed valid (frontend stored it on login)
     *  2. If OFFICE: check real public IP against office_ip_config table
     *  3. Check device fingerprint binding
     *  4. Mark attendance
     */
    @PostMapping("/mark-login")
    public ResponseEntity<Map<String, Object>> markLogin(
            @RequestBody Map<String, String> body,
            HttpServletRequest request) {

        Map<String, Object> response = new LinkedHashMap<>();
        try {
            String empId       = body.getOrDefault("empId", "").trim().toUpperCase();
            String loginType   = body.getOrDefault("loginType", "OFFICE").trim().toUpperCase();
            String fingerprint = body.getOrDefault("fingerprint", "").trim();
            String deviceInfo  = body.getOrDefault("deviceInfo", "Unknown device");

            if (empId.isEmpty()) {
                response.put("success", false);
                response.put("message", "Employee ID is required.");
                return ResponseEntity.badRequest().body(response);
            }

            // Get the real public IP sent by the frontend
            String clientIp = ipValidationService.getClientPublicIp(request);

            // ── STEP 1: IP CHECK (only for OFFICE attendance) ──────────────
            if ("OFFICE".equals(loginType)) {
                if (!ipValidationService.isAllowedOfficeIp(clientIp)) {
                    response.put("success",  false);
                    response.put("code",     "IP_NOT_ALLOWED");
                    response.put("detectedIp", clientIp);
                    response.put("message",
                        "Attendance can only be marked from an approved office public IP. " +
                        "Your current IP (" + clientIp + ") is not in the allowed list. " +
                        "Please connect to the office network.");
                    return ResponseEntity.status(403).body(response);
                }
            }

            // ── STEP 2: DEVICE CHECK ────────────────────────────────────────
            String deviceStatus = deviceService.checkDevice(empId, fingerprint);

            switch (deviceStatus) {
                case "NEW_DEVICE" -> {
                    // First attendance from this device — register it automatically
                    deviceService.registerDevice(empId, fingerprint, deviceInfo, clientIp);
                    // Fall through to mark attendance
                }
                case "MATCH" -> {
                    // Device matches — proceed
                }
                case "MISMATCH" -> {
                    response.put("success", false);
                    response.put("code",    "DEVICE_MISMATCH");
                    response.put("message",
                        "This device is not recognized. Your attendance is bound to a specific device. " +
                        "If you changed your device, please use 'Request Device Reset' from your dashboard.");
                    return ResponseEntity.status(403).body(response);
                }
                case "RESET_PENDING" -> {
                    response.put("success", false);
                    response.put("code",    "RESET_PENDING");
                    response.put("message",
                        "Your device reset request is pending admin approval. " +
                        "Please wait or contact your admin.");
                    return ResponseEntity.status(403).body(response);
                }
                case "CLAIMED_BY_OTHER" -> {
                    response.put("success", false);
                    response.put("code",    "DEVICE_CLAIMED");
                    response.put("message",
                        "This device/browser profile is already registered to another employee. " +
                        "Each employee must use their own browser profile for attendance.");
                    return ResponseEntity.status(403).body(response);
                }
                default -> {
                    response.put("success", false);
                    response.put("code",    "DEVICE_ERROR");
                    response.put("message", "Device verification failed. Please try again.");
                    return ResponseEntity.status(403).body(response);
                }
            }

            // ── STEP 3: MARK ATTENDANCE ─────────────────────────────────────
            Map<String, Object> att = attendanceService.markLogin(empId, loginType, clientIp);

            boolean alreadyMarked = Boolean.TRUE.equals(att.get("alreadyMarked"));
            response.put("success",    true);
            response.put("code",       alreadyMarked ? "ALREADY_MARKED" : "MARKED");
            response.put("message",    alreadyMarked
                ? (String) att.get("message")
                : (deviceStatus.equals("NEW_DEVICE")
                    ? "✅ Device registered! Attendance marked as " + loginType + "."
                    : "✅ Attendance marked as " + loginType + ". Have a great day!")
            );
            response.put("attendance", att);
            response.put("detectedIp", clientIp);
            response.put("deviceStatus", deviceStatus);
            return ResponseEntity.ok(response);

        } catch (RuntimeException e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

//    /**
//     * POST /api/attendance/mark-logout
//     * Body: { "empId": "EMP001" }
//     * No IP/device check needed for logout.
//     */
//    @PostMapping("/mark-logout")
//    public ResponseEntity<Map<String, Object>> markLogout(@RequestBody Map<String, String> body) {
//        Map<String, Object> response = new LinkedHashMap<>();
//        try {
//            String empId = body.getOrDefault("empId", "").trim().toUpperCase();
//
//
//
//            Map<String, Object> att = attendanceService.markLogout(empId);
//            response.put("success",    true);
//            response.put("message",    "✅ Logout marked. Total: " + att.get("totalHours") + ". See you tomorrow!");
//            response.put("attendance", att);
//            return ResponseEntity.ok(response);
//        } catch (RuntimeException e) {
//            response.put("success", false);
//            response.put("message", e.getMessage());
//            return ResponseEntity.badRequest().body(response);
//        }
//    }


    /**
     * POST /api/attendance/mark-logout
     * Body: { "empId": "EMP001", "fingerprint": "abc123..." }
     *
     * Validations:
     *  1. empId must not be blank
     *  2. Device fingerprint must match the registered device (same device that logged in)
     *  3. A login record must exist for today (handled in AttendanceService)
     *  4. Must not have already logged out today (handled in AttendanceService)
     *
     * NOTE: No IP check on logout — employee may leave office before logging out
     *       (e.g. forgets, uses mobile data on way home). Device check is sufficient.
     */
    @PostMapping("/mark-logout")
    public ResponseEntity<Map<String, Object>> markLogout(
            @RequestBody Map<String, Object> body,
            HttpServletRequest request) {

        Map<String, Object> response = new LinkedHashMap<>();
        try {
            String empId = String.valueOf(body.getOrDefault("empId", "")).trim().toUpperCase();
            String fingerprint = String.valueOf(body.getOrDefault("fingerprint", "")).trim();

            if (empId.isEmpty()) {
                response.put("success", false);
                response.put("message", "Employee ID is required.");
                return ResponseEntity.badRequest().body(response);
            }

            if (fingerprint.isEmpty()) {
                response.put("success", false);
                response.put("message", "Fingerprint is required.");
                return ResponseEntity.badRequest().body(response);
            }

            String deviceStatus = deviceService.checkDevice(empId, fingerprint);

            switch (deviceStatus) {
                case "MATCH" -> { }
                case "NEW_DEVICE" -> {
                    response.put("success", false);
                    response.put("code", "DEVICE_NOT_REGISTERED");
                    response.put("message", "No registered device found. Logout must be done from your registered device.");
                    return ResponseEntity.status(403).body(response);
                }
                case "MISMATCH" -> {
                    response.put("success", false);
                    response.put("code", "DEVICE_MISMATCH");
                    response.put("message", "This device is not recognized. Logout must be done from the same device you used to log in.");
                    return ResponseEntity.status(403).body(response);
                }
                case "RESET_PENDING" -> {
                    response.put("success", false);
                    response.put("code", "RESET_PENDING");
                    response.put("message", "Your device reset is pending. Contact admin to resolve before logging out.");
                    return ResponseEntity.status(403).body(response);
                }
                case "CLAIMED_BY_OTHER" -> {
                    response.put("success", false);
                    response.put("code", "DEVICE_CLAIMED");
                    response.put("message", "This device is registered to another employee.");
                    return ResponseEntity.status(403).body(response);
                }
                default -> {
                    response.put("success", false);
                    response.put("code", "DEVICE_ERROR");
                    response.put("message", "Device verification failed.");
                    return ResponseEntity.status(403).body(response);
                }
            }

            Map<String, Object> att = attendanceService.markLogout(empId);

            response.put("success", true);
            response.put("message", "✅ Logout marked. Total: " + att.get("totalHours") + ". See you tomorrow!");
            response.put("attendance", att);
            return ResponseEntity.ok(response);

        } catch (RuntimeException e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }





    /**
     * GET /api/attendance/my-history?empId=EMP001
     */
    @GetMapping("/my-history")
    public ResponseEntity<?> myHistory(@RequestParam String empId) {
        return ResponseEntity.ok(attendanceService.getMyHistory(empId.trim().toUpperCase()));
    }

    /**
     * GET /api/attendance/today-status?empId=EMP001
     * Returns today's record for an employee (to show status on dashboard load).
     */
    @GetMapping("/today-status")
    public ResponseEntity<Map<String, Object>> todayStatus(@RequestParam String empId) {
        Map<String, Object> response = new LinkedHashMap<>();
        String uid = empId.trim().toUpperCase();
        var records = attendanceService.getMyHistory(uid);
        String today = LocalDate.now().toString();
        var todayRec = records.stream()
                .filter(r -> today.equals(r.get("date")))
                .findFirst()
                .orElse(null);
        response.put("hasRecord", todayRec != null);
        if (todayRec != null) response.put("attendance", todayRec);
        return ResponseEntity.ok(response);
    }

    // ── Admin endpoints ──────────────────────────────────────────────────

    /** GET /api/attendance/today-all */
    @GetMapping("/today-all")
    public ResponseEntity<?> todayAll() {
        return ResponseEntity.ok(attendanceService.getTodayAll());
    }

    /** GET /api/attendance/dashboard-stats */
    @GetMapping("/dashboard-stats")
    public ResponseEntity<?> dashboardStats() {
        return ResponseEntity.ok(attendanceService.getDashboardStats());
    }

    /** GET /api/attendance/report?start=2024-01-01&end=2024-01-31 */
    @GetMapping("/report")
    public ResponseEntity<?> report(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        return ResponseEntity.ok(attendanceService.getReport(start, end));
    }
}
