package com.attendance.service;

import com.attendance.model.Attendance;
import com.attendance.repository.AttendanceRepository;
import com.attendance.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class AttendanceService {

    private final AttendanceRepository attendanceRepo;
    private final EmployeeRepository   employeeRepo;

    public Map<String, Object> markLogin(String empId, String loginType, String ip) {
        LocalDate today = LocalDate.now();
        Optional<Attendance> existing = attendanceRepo.findByEmpIdAndDate(empId, today);

        if (existing.isPresent()) {
            Map<String, Object> r = toMap(existing.get());
            Attendance att = existing.get();
            r.put("alreadyMarked", true);
            r.put("message", att.getLogoutTime() == null
                ? "Already logged in today at " + att.getLoginTime().toLocalTime().toString().substring(0, 5)
                : "Attendance already complete for today");
            return r;
        }

        Attendance att = Attendance.builder()
                .empId(empId)
                .date(today)
                .loginTime(LocalDateTime.now())
                .loginType(loginType)
                .loginIp(ip)
                .status("PRESENT")
                .build();
        attendanceRepo.save(att);
        log.info("LOGIN: {} type={} ip={}", empId, loginType, ip);

        Map<String, Object> r = toMap(att);
        r.put("alreadyMarked", false);
        return r;
    }

    public Map<String, Object> markLogout(String empId) {
        Attendance att = attendanceRepo.findByEmpIdAndDate(empId, LocalDate.now())
                .orElseThrow(() -> new RuntimeException("No login found for today. Please mark attendance first."));

        if (att.getLogoutTime() != null) {
            throw new RuntimeException("Already logged out today at " +
                    att.getLogoutTime().toLocalTime().toString().substring(0, 5));
        }

        att.setLogoutTime(LocalDateTime.now());
        Duration d = Duration.between(att.getLoginTime(), att.getLogoutTime());
        att.setTotalHours(Math.abs(d.toHours()) + "h " + Math.abs(d.toMinutesPart()) + "m");
        attendanceRepo.save(att);
        log.info("LOGOUT: {} worked {}", empId, att.getTotalHours());
        return toMap(att);
    }

    public Map<String, Object> getDashboardStats() {
        LocalDate today = LocalDate.now();
        long total   = Math.max(0, employeeRepo.count() - 1); // exclude admin
        long present = attendanceRepo.countByDate(today);
        long office  = attendanceRepo.countByDateAndType(today, "OFFICE");
        long wfh     = attendanceRepo.countByDateAndType(today, "WFH");
        Map<String, Object> s = new LinkedHashMap<>();
        s.put("totalEmployees", total);
        s.put("presentToday",   present);
        s.put("officeToday",    office);
        s.put("wfhToday",       wfh);
        s.put("absentToday",    Math.max(0, total - present));
        s.put("date",           today.toString());
        return s;
    }

    public List<Map<String, Object>> getMyHistory(String empId) {
        return attendanceRepo.findByEmpIdOrderByDateDesc(empId)
                .stream().map(this::toMap).toList();
    }

    public List<Map<String, Object>> getTodayAll() {
        return attendanceRepo.findByDateOrderByEmpIdAsc(LocalDate.now())
                .stream().map(this::toMapWithName).toList();
    }

    public List<Map<String, Object>> getReport(LocalDate start, LocalDate end) {
        return attendanceRepo.findByDateRange(start, end)
                .stream().map(this::toMapWithName).toList();
    }

    private Map<String, Object> toMap(Attendance a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id",          a.getId());
        m.put("empId",       a.getEmpId());
        m.put("date",        a.getDate().toString());
        m.put("loginTime",   a.getLoginTime() != null  ? a.getLoginTime().toString()  : null);
        m.put("logoutTime",  a.getLogoutTime() != null ? a.getLogoutTime().toString() : null);
        m.put("totalHours",  a.getTotalHours() != null ? a.getTotalHours() : "—");
        m.put("loginType",   a.getLoginType());
        m.put("loginIp",     a.getLoginIp());
        m.put("status",      a.getStatus());
        return m;
    }

    private Map<String, Object> toMapWithName(Attendance a) {
        Map<String, Object> m = toMap(a);
        employeeRepo.findByEmpId(a.getEmpId()).ifPresent(e -> {
            m.put("name",       e.getName());
            m.put("department", e.getDepartment() != null ? e.getDepartment() : "");
        });
        return m;
    }
}
