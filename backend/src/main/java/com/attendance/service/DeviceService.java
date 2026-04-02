package com.attendance.service;

import com.attendance.model.EmployeeDevice;
import com.attendance.repository.EmployeeDeviceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Device Binding Service
 *
 * Result codes from checkDevice():
 *   NEW_DEVICE      – no device registered for this employee yet → auto-register
 *   MATCH           – fingerprint matches → allow
 *   MISMATCH        – fingerprint does not match → block, prompt to request reset
 *   RESET_PENDING   – employee requested reset, awaiting admin → block
 *   CLAIMED_BY_OTHER – fingerprint already registered to a different employee → block
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DeviceService {

    private final EmployeeDeviceRepository deviceRepo;

    /**
     * Core device check. Returns one of the result codes above.
     */
//    public String checkDevice(String empId, String fingerprint) {
//        if (fingerprint == null || fingerprint.isBlank()) {
//            log.warn("Empty fingerprint for empId: {}", empId);
//            return "MISMATCH";
//        }
//
//        // Case D: fingerprint already registered to a DIFFERENT employee → block
//        if (deviceRepo.existsByDeviceFingerprintAndEmpIdNot(fingerprint, empId)) {
//            log.warn("Fingerprint {} already bound to a different employee. Blocking {}", fingerprint.substring(0, 8), empId);
//            return "CLAIMED_BY_OTHER";
//        }
//
//        Optional<EmployeeDevice> existing = deviceRepo.findByEmpId(empId);
//        if (existing.isEmpty()) {
//            return "NEW_DEVICE";
//        }
//
//        EmployeeDevice device = existing.get();
//
//        if (Boolean.TRUE.equals(device.getResetRequested())) {
//            return "RESET_PENDING";
//        }
//
//        if (device.getDeviceFingerprint().equals(fingerprint)) {
//            return "MATCH";
//        }
//
//        log.warn("Device MISMATCH for empId: {} | expected: {}... got: {}...",
//                empId,
//                device.getDeviceFingerprint().substring(0, Math.min(8, device.getDeviceFingerprint().length())),
//                fingerprint.substring(0, Math.min(8, fingerprint.length())));
//        return "MISMATCH";
//    }


    public String checkDevice(String empId, String fingerprint) {
        if (fingerprint == null || fingerprint.isBlank()) {
            log.warn("Empty fingerprint for empId: {}", empId);
            return "MISMATCH";
        }

        // Check if fingerprint belongs to a DIFFERENT employee
        boolean claimedByOther = deviceRepo.existsByDeviceFingerprintAndEmpIdNot(fingerprint, empId);
        if (claimedByOther) {
            // If that other employee has a reset pending, their device is effectively
            // released — don't block the new employee coming in on this fingerprint
            var otherDevice = deviceRepo.findByDeviceFingerprint(fingerprint);
            boolean otherIsResetPending = otherDevice
                    .map(d -> Boolean.TRUE.equals(d.getResetRequested()))
                    .orElse(false);

            if (!otherIsResetPending) {
                log.warn("Fingerprint collision: {} already bound to different employee. Blocking {}",
                        fingerprint.substring(0, Math.min(8, fingerprint.length())), empId);
                return "CLAIMED_BY_OTHER";
            }
            log.info("Fingerprint {} on reset-pending device — treating {} as NEW_DEVICE",
                    fingerprint.substring(0, Math.min(8, fingerprint.length())), empId);
        }

        Optional<EmployeeDevice> existing = deviceRepo.findByEmpId(empId);
        if (existing.isEmpty()) {
            return "NEW_DEVICE";
        }

        EmployeeDevice device = existing.get();

        if (Boolean.TRUE.equals(device.getResetRequested())) {
            return "RESET_PENDING";
        }

        if (device.getDeviceFingerprint().equals(fingerprint)) {
            return "MATCH";
        }

        log.warn("Device MISMATCH for empId: {} | expected: {}... got: {}...",
                empId,
                device.getDeviceFingerprint().substring(0, Math.min(8, device.getDeviceFingerprint().length())),
                fingerprint.substring(0, Math.min(8, fingerprint.length())));
        return "MISMATCH";
    }





    /**
     * Register a new device fingerprint for an employee.
     * Called automatically on first attendance mark.
     */
    public void registerDevice(String empId, String fingerprint, String deviceInfo, String ip) {
        deviceRepo.findByEmpId(empId).ifPresent(deviceRepo::delete);
        EmployeeDevice device = EmployeeDevice.builder()
                .empId(empId)
                .deviceFingerprint(fingerprint)
                .deviceInfo(deviceInfo != null ? deviceInfo : "Unknown device")
                .registeredIp(ip)
                .resetRequested(false)
                .isActive(true)
                .build();
        deviceRepo.save(device);
        log.info("Device registered for: {} | info: {}", empId, deviceInfo);
    }

    /**
     * Employee requests a device reset (e.g. new laptop, reformatted machine).
     * Admin must approve before device is actually cleared.
     */
    public void requestReset(String empId, String reason) {
        EmployeeDevice device = deviceRepo.findByEmpId(empId)
                .orElseThrow(() -> new RuntimeException("No device registered for: " + empId));
        device.setResetRequested(true);
        device.setResetReason(reason != null ? reason : "No reason provided");
        deviceRepo.save(device);
        log.info("Device reset requested by: {} reason: {}", empId, reason);
    }

    /**
     * Admin approves a device reset request — clears the bound device.
     * Employee's next attendance mark will auto-register the new device.
     */
    public void approveReset(String empId) {
        deviceRepo.findByEmpId(empId).ifPresent(deviceRepo::delete);
        log.info("Device reset APPROVED by admin for: {}", empId);
    }

    /**
     * Admin force-resets a device directly (no request needed).
     */
    public void adminForceReset(String empId) {
        deviceRepo.findByEmpId(empId).ifPresent(deviceRepo::delete);
        log.info("Device force-reset by admin for: {}", empId);
    }

    /**
     * Get all pending reset requests (for admin dashboard).
     */
    public List<Map<String, Object>> getPendingResets() {
        return deviceRepo.findByResetRequestedTrue().stream().map(d -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("empId", d.getEmpId());
            m.put("deviceInfo", d.getDeviceInfo());
            m.put("registeredAt", d.getRegisteredAt() != null ? d.getRegisteredAt().toString() : null);
            m.put("resetReason", d.getResetReason());
            return m;
        }).toList();
    }

    /**
     * Get device info for one employee (for admin).
     */
    public Map<String, Object> getDeviceInfo(String empId) {
        Map<String, Object> m = new LinkedHashMap<>();
        deviceRepo.findByEmpId(empId).ifPresentOrElse(d -> {
            m.put("registered", true);
            m.put("deviceInfo", d.getDeviceInfo());
            m.put("registeredAt", d.getRegisteredAt() != null ? d.getRegisteredAt().toString() : null);
            m.put("registeredIp", d.getRegisteredIp());
            m.put("resetRequested", d.getResetRequested());
            m.put("resetReason", d.getResetReason());
        }, () -> m.put("registered", false));
        return m;
    }
}
