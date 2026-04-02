package com.attendance.repository;

import com.attendance.model.EmployeeDevice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface EmployeeDeviceRepository extends JpaRepository<EmployeeDevice, Long> {
    Optional<EmployeeDevice> findByEmpId(String empId);
    Optional<EmployeeDevice> findByDeviceFingerprint(String deviceFingerprint); // ← ADD THIS LINE

    List<EmployeeDevice> findByResetRequestedTrue();
    boolean existsByEmpId(String empId);
    // Ensure one device token can't be claimed by two employees
    boolean existsByDeviceFingerprintAndEmpIdNot(String fingerprint, String empId);
}
