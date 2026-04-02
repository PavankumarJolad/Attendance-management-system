package com.attendance.config;

import com.attendance.model.Employee;
import com.attendance.model.OfficeIpConfig;
import com.attendance.repository.EmployeeRepository;
import com.attendance.repository.OfficeIpConfigRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final EmployeeRepository    employeeRepo;
    private final OfficeIpConfigRepository ipConfigRepo;
    private final BCryptPasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        log.info("=== DataInitializer running ===");
        seedEmployees();
        seedOfficeIps();
        log.info("=== DataInitializer done ===");
        log.info("Login: ADMIN001/admin123 | EMP001-EMP005/pass123");
        log.info("Office IPs seeded: 183.82.108.74 | 183.82.98.77");
    }

    private void seedEmployees() {
        if (employeeRepo.count() > 0) {
            // Hash any plain-text passwords (migration safety)
            employeeRepo.findAll().forEach(emp -> {
                if (emp.getPasswordHash() != null && emp.getPasswordHash().startsWith("PLAIN:")) {
                    String raw = emp.getPasswordHash().substring(6);
                    emp.setPasswordHash(passwordEncoder.encode(raw));
                    employeeRepo.save(emp);
                }
            });
            return;
        }

        Object[][] seeds = {
            {"ADMIN001", "System Admin",   "IT",          "admin@company.com",  "admin123", "ADMIN"},
            {"EMP001",   "Rahul Sharma",   "Engineering", "rahul@company.com",  "pass123",  "EMPLOYEE"},
            {"EMP002",   "Priya Patel",    "HR",          "priya@company.com",  "pass123",  "EMPLOYEE"},
            {"EMP003",   "Arjun Mehta",    "Finance",     "arjun@company.com",  "pass123",  "EMPLOYEE"},
            {"EMP004",   "Sneha Reddy",    "Marketing",   "sneha@company.com",  "pass123",  "EMPLOYEE"},
            {"EMP005",   "Vikram Singh",   "Engineering", "vikram@company.com", "pass123",  "EMPLOYEE"},
        };

        for (Object[] s : seeds) {
            employeeRepo.save(Employee.builder()
                .empId((String) s[0])
                .name((String) s[1])
                .department((String) s[2])
                .email((String) s[3])
                .passwordHash(passwordEncoder.encode((String) s[4]))
                .role((String) s[5])
                .isActive(true)
                .build());
            log.info("Created employee: {} ({})", s[0], s[4]);
        }
    }

    private void seedOfficeIps() {
        // Your two real office public IPs
        addIpIfMissing("Main Office WiFi",   "183.82.108.74");
        addIpIfMissing("Branch Office WiFi", "183.82.98.77");
    }

    private void addIpIfMissing(String label, String ip) {
        if (!ipConfigRepo.existsByIpAddress(ip)) {
            ipConfigRepo.save(OfficeIpConfig.builder()
                .label(label)
                .ipAddress(ip)
                .active(true)
                .build());
            log.info("Office IP seeded: {} → {}", label, ip);
        }
    }
}
