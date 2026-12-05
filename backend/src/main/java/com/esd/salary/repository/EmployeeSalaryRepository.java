package com.esd.salary.repository;

import com.esd.salary.entity.EmployeeSalary;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EmployeeSalaryRepository extends JpaRepository<EmployeeSalary, Long> {

    @Query("""
        SELECT s FROM EmployeeSalary s
        JOIN FETCH s.employee e
        JOIN FETCH e.department
        LEFT JOIN FETCH s.disbursedBy
        ORDER BY s.payMonth DESC, s.paymentDate DESC, s.id DESC
        """)
    List<EmployeeSalary> findAllDetailed();

    @Query("""
        SELECT s FROM EmployeeSalary s
        JOIN FETCH s.employee e
        JOIN FETCH e.department
        LEFT JOIN FETCH s.disbursedBy
        WHERE s.id = :id
        """)
    Optional<EmployeeSalary> findByIdDetailed(@Param("id") Long id);

    @Query("""
        SELECT s FROM EmployeeSalary s
        JOIN FETCH s.employee e
        JOIN FETCH e.department
        LEFT JOIN FETCH s.disbursedBy
        WHERE e.employeeId = :employeeId
        ORDER BY s.payMonth DESC, s.paymentDate DESC, s.id DESC
        """)
    List<EmployeeSalary> findByEmployeeIdDetailed(@Param("employeeId") Long employeeId);

    @Query("""
        SELECT s FROM EmployeeSalary s
        JOIN FETCH s.employee e
        WHERE e.employeeId IN :employeeIds AND s.payMonth = :payMonth
        """)
    List<EmployeeSalary> findExistingForMonth(@Param("employeeIds") List<Long> employeeIds,
                                              @Param("payMonth") String payMonth);

    @Query("SELECT s FROM EmployeeSalary s JOIN FETCH s.employee WHERE s.payMonth = :payMonth")
    List<EmployeeSalary> findByPayMonth(@Param("payMonth") String payMonth);
}
