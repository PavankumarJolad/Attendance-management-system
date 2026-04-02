package com.attendance.repository;

import com.attendance.model.OfficeIpConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface OfficeIpConfigRepository extends JpaRepository<OfficeIpConfig, Long> {
    List<OfficeIpConfig> findByActiveTrue();
    boolean existsByIpAddress(String ipAddress);
}
