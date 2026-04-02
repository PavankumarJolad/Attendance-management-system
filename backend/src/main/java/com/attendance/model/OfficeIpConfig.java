package com.attendance.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "office_ip_config")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class OfficeIpConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Human-readable label, e.g. "Main Office WiFi", "Branch Office"
    @Column(nullable = false, length = 100)
    private String label;

    // The real public IP address of that WiFi / network
    @Column(name = "ip_address", nullable = false, unique = true, length = 50)
    private String ipAddress;

    // Admin can enable/disable without deleting
    @Builder.Default
    private boolean active = true;
}
