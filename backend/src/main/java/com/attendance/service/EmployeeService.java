package com.attendance.service;

import com.attendance.model.Employee;
import com.attendance.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmployeeService {

    private final EmployeeRepository    employeeRepo;
    private final BCryptPasswordEncoder passwordEncoder;

    public List<Map<String, Object>> getAllEmployees() {
        return employeeRepo.findAll().stream().map(this::toMap).toList();
    }

    public Map<String, Object> addEmployee(String empId, String name, String department,
                                            String email, String password) {
        String uid = empId.trim().toUpperCase();
        if (employeeRepo.existsByEmpId(uid)) {
            throw new RuntimeException("Employee ID already exists: " + uid);
        }
        if (employeeRepo.existsByEmail(email.trim().toLowerCase())) {
            throw new RuntimeException("Email already registered: " + email);
        }
        Employee emp = Employee.builder()
                .empId(uid)
                .name(name.trim())
                .department(department != null ? department.trim() : null)
                .email(email.trim().toLowerCase())
                .passwordHash(passwordEncoder.encode(password))
                .role("EMPLOYEE")
                .isActive(true)
                .build();
        employeeRepo.save(emp);
        log.info("Employee added: {}", uid);
        return toMap(emp);
    }

    public Map<String, Object> deactivate(Long id) {
        Employee emp = employeeRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Employee not found: " + id));
        emp.setIsActive(false);
        employeeRepo.save(emp);
        log.info("Employee deactivated: {}", emp.getEmpId());
        return toMap(emp);
    }

    public Map<String, Object> activate(Long id) {
        Employee emp = employeeRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Employee not found: " + id));
        emp.setIsActive(true);
        employeeRepo.save(emp);
        log.info("Employee activated: {}", emp.getEmpId());
        return toMap(emp);
    }

    private Map<String, Object> toMap(Employee e) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id",         e.getId());
        m.put("empId",      e.getEmpId());
        m.put("name",       e.getName());
        m.put("email",      e.getEmail());
        m.put("department", e.getDepartment() != null ? e.getDepartment() : "");
        m.put("role",       e.getRole());
        m.put("isActive",   e.getIsActive());
        return m;
    }
}
