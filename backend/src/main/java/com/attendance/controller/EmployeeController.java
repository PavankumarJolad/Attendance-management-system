package com.attendance.controller;

import com.attendance.service.EmployeeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/employees")
@RequiredArgsConstructor
public class EmployeeController {

    private final EmployeeService employeeService;

    /** GET /api/employees */
    @GetMapping
    public ResponseEntity<?> getAll() {
        return ResponseEntity.ok(employeeService.getAllEmployees());
    }

    /**
     * POST /api/employees
     * Body: { "empId": "EMP010", "name": "...", "department": "...", "email": "...", "password": "..." }
     */
    @PostMapping
    public ResponseEntity<Map<String, Object>> add(@RequestBody Map<String, String> body) {
        Map<String, Object> response = new LinkedHashMap<>();
        try {
            var emp = employeeService.addEmployee(
                    body.get("empId"),
                    body.get("name"),
                    body.get("department"),
                    body.get("email"),
                    body.get("password")
            );
            response.put("success",  true);
            response.put("message",  "Employee added successfully.");
            response.put("employee", emp);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /** PUT /api/employees/{id}/deactivate */
    @PutMapping("/{id}/deactivate")
    public ResponseEntity<Map<String, Object>> deactivate(@PathVariable Long id) {
        Map<String, Object> response = new LinkedHashMap<>();
        try {
            response.put("success",  true);
            response.put("message",  "Employee deactivated.");
            response.put("employee", employeeService.deactivate(id));
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /** PUT /api/employees/{id}/activate */
    @PutMapping("/{id}/activate")
    public ResponseEntity<Map<String, Object>> activate(@PathVariable Long id) {
        Map<String, Object> response = new LinkedHashMap<>();
        try {
            response.put("success",  true);
            response.put("message",  "Employee activated.");
            response.put("employee", employeeService.activate(id));
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }
}
