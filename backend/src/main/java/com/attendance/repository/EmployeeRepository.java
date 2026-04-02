package com.attendance.repository;

import com.attendance.model.Employee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface EmployeeRepository extends JpaRepository<Employee, Long> {
    Optional<Employee> findByEmpId(String empId);
    Optional<Employee> findByEmail(String email);
    boolean existsByEmpId(String empId);
    boolean existsByEmail(String email);
    List<Employee> findByIsActiveTrue();
}
