package com.attendance.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "employee_devices")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class EmployeeDevice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // One device per employee (unique)
    @Column(name = "emp_id", unique = true, nullable = false, length = 20)
    private String empId;

    // Browser/device fingerprint hash generated on the frontend
    @Column(name = "device_fingerprint", nullable = false)
    private String deviceFingerprint;

    // Human-readable info: browser, OS, screen
    @Column(name = "device_info", length = 255)
    private String deviceInfo;

    @Column(name = "registered_at")
    private LocalDateTime registeredAt;

    @Column(name = "registered_ip", length = 50)
    private String registeredIp;

    // Employee requested a device reset (awaiting admin approval)
    @Column(name = "reset_requested")
    @Builder.Default
    private Boolean resetRequested = false;

    @Column(name = "reset_reason")
    private String resetReason;

    @Column(name = "is_active")
    @Builder.Default
    private Boolean isActive = true;

    @PrePersist
    public void prePersist() {
        this.registeredAt = LocalDateTime.now();
    }
}
