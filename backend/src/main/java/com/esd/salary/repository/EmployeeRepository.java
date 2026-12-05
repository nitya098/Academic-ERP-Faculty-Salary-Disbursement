package com.esd.salary.repository;

import com.esd.salary.entity.Employee;
import com.esd.salary.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    @Query("SELECT e FROM Employee e JOIN FETCH e.department WHERE LOWER(e.email) = LOWER(:email)")
    Optional<Employee> findByEmailWithDepartment(@Param("email") String email);

    @Query("SELECT e FROM Employee e JOIN FETCH e.department WHERE e.employeeId = :id")
    Optional<Employee> findByIdWithDepartment(@Param("id") Long id);

    @Query("SELECT e FROM Employee e JOIN FETCH e.department ORDER BY e.department.name ASC, e.firstName ASC, e.lastName ASC")
    List<Employee> findAllWithDepartment();

    @Query("SELECT e FROM Employee e JOIN FETCH e.department WHERE e.employeeId IN :ids")
    List<Employee> findAllByIdInWithDepartment(@Param("ids") List<Long> ids);

    Optional<Employee> findFirstByRoleOrderByEmployeeIdAsc(Role role);

    boolean existsByEmailIgnoreCase(String email);
}
