package com.attendance.service;

import com.attendance.model.Employee;
import com.attendance.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Auth Service — handles portal login only.
 * Login checks ONLY credentials (empId or email + password).
 * NO IP validation here. NO device check here.
 * IP + device validation happens only at Mark Attendance time.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final EmployeeRepository    employeeRepo;
    private final BCryptPasswordEncoder passwordEncoder;

    /**
     * Portal login — empId or email + password.
     * Returns user info on success, error message on failure.
     */
    public Map<String, Object> login(String identifier, String password) {
        // Support both empId (EMP001) and email login
        Optional<Employee> empOpt = identifier.contains("@")
                ? employeeRepo.findByEmail(identifier.trim().toLowerCase())
                : employeeRepo.findByEmpId(identifier.trim().toUpperCase());

        if (empOpt.isEmpty()) {
            return fail("Invalid employee ID / email or password.");
        }

        Employee emp = empOpt.get();

        if (!Boolean.TRUE.equals(emp.getIsActive())) {
            return fail("Your account has been deactivated. Contact admin.");
        }

        if (!passwordEncoder.matches(password, emp.getPasswordHash())) {
            return fail("Invalid employee ID / email or password.");
        }

        log.info("Login success: {} ({})", emp.getEmpId(), emp.getRole());

        Map<String, Object> user = new LinkedHashMap<>();
        user.put("id",         emp.getId());
        user.put("empId",      emp.getEmpId());
        user.put("name",       emp.getName());
        user.put("email",      emp.getEmail());
        user.put("role",       emp.getRole());
        user.put("department", emp.getDepartment() != null ? emp.getDepartment() : "");

        Map<String, Object> r = new LinkedHashMap<>();
        r.put("success", true);
        r.put("message", "Welcome back, " + emp.getName().split(" ")[0] + "!");
        r.put("user", user);
        return r;
    }

    private Map<String, Object> fail(String message) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("success", false);
        r.put("message", message);
        return r;
    }
}
