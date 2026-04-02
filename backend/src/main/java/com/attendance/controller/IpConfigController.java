package com.attendance.controller;

import com.attendance.model.OfficeIpConfig;
import com.attendance.repository.OfficeIpConfigRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/ip-config")
@RequiredArgsConstructor
public class IpConfigController {

    private final OfficeIpConfigRepository ipConfigRepo;

    /** GET /api/ip-config — list all configured IPs */
    @GetMapping
    public ResponseEntity<?> getAll() {
        return ResponseEntity.ok(ipConfigRepo.findAll());
    }

    /**
     * POST /api/ip-config
     * Body: { "label": "Main Office WiFi", "ipAddress": "183.82.108.74" }
     */
    @PostMapping
    public ResponseEntity<Map<String, Object>> add(@RequestBody Map<String, String> body) {
        Map<String, Object> response = new LinkedHashMap<>();
        String ip    = body.getOrDefault("ipAddress", "").trim();
        String label = body.getOrDefault("label", "").trim();

        if (ip.isEmpty() || label.isEmpty()) {
            response.put("success", false);
            response.put("message", "Both label and IP address are required.");
            return ResponseEntity.badRequest().body(response);
        }

        if (ipConfigRepo.existsByIpAddress(ip)) {
            response.put("success", false);
            response.put("message", "IP address already exists: " + ip);
            return ResponseEntity.badRequest().body(response);
        }

        OfficeIpConfig config = OfficeIpConfig.builder()
                .label(label)
                .ipAddress(ip)
                .active(true)
                .build();
        ipConfigRepo.save(config);

        response.put("success", true);
        response.put("message", "IP added: " + ip);
        response.put("config",  config);
        return ResponseEntity.ok(response);
    }

    /** DELETE /api/ip-config/{id} */
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> delete(@PathVariable Long id) {
        Map<String, Object> response = new LinkedHashMap<>();
        ipConfigRepo.deleteById(id);
        response.put("success", true);
        response.put("message", "IP removed.");
        return ResponseEntity.ok(response);
    }

    /** PATCH /api/ip-config/{id}/toggle — enable or disable without deleting */
    @PatchMapping("/{id}/toggle")
    public ResponseEntity<Map<String, Object>> toggle(@PathVariable Long id) {
        Map<String, Object> response = new LinkedHashMap<>();
        OfficeIpConfig config = ipConfigRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("IP config not found: " + id));
        config.setActive(!config.isActive());
        ipConfigRepo.save(config);
        response.put("success", true);
        response.put("message", "IP " + (config.isActive() ? "enabled" : "disabled") + ": " + config.getIpAddress());
        response.put("config",  config);
        return ResponseEntity.ok(response);
    }
}
