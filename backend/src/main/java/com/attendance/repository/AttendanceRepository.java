package com.attendance.repository;

import com.attendance.model.Attendance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface AttendanceRepository extends JpaRepository<Attendance, Long> {
    Optional<Attendance> findByEmpIdAndDate(String empId, LocalDate date);
    List<Attendance> findByEmpIdOrderByDateDesc(String empId);
    List<Attendance> findByDateOrderByEmpIdAsc(LocalDate date);

    @Query("SELECT a FROM Attendance a WHERE a.date BETWEEN :start AND :end ORDER BY a.date DESC, a.empId ASC")
    List<Attendance> findByDateRange(@Param("start") LocalDate start, @Param("end") LocalDate end);

    @Query("SELECT COUNT(a) FROM Attendance a WHERE a.date = :date")
    long countByDate(@Param("date") LocalDate date);

    @Query("SELECT COUNT(a) FROM Attendance a WHERE a.date = :date AND a.loginType = :type")
    long countByDateAndType(@Param("date") LocalDate date, @Param("type") String type);
}
