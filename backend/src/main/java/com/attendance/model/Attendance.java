package com.attendance.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "attendance",
       uniqueConstraints = @UniqueConstraint(columnNames = {"emp_id", "date"}))
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class Attendance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "emp_id", nullable = false, length = 20)
    private String empId;

    @Column(nullable = false)
    private LocalDate date;

    @Column(name = "login_time")
    private LocalDateTime loginTime;

    @Column(name = "logout_time")
    private LocalDateTime logoutTime;

    @Column(name = "total_hours", length = 20)
    private String totalHours;

    // "OFFICE" or "WFH"
    @Column(name = "login_type", nullable = false, length = 10)
    @Builder.Default
    private String loginType = "OFFICE";

    @Column(name = "login_ip", length = 50)
    private String loginIp;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String status = "PRESENT";

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        this.createdAt = LocalDateTime.now();
    }
}
