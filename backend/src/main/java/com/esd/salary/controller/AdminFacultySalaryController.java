package com.esd.salary.controller;

import com.esd.salary.dto.BatchDisbursementResult;
import com.esd.salary.dto.DepartmentResponse;
import com.esd.salary.dto.DisburseSalaryRequest;
import com.esd.salary.dto.DisbursementResponse;
import com.esd.salary.dto.FacultySalaryResponse;
import com.esd.salary.dto.UpdateDisbursementRequest;
import com.esd.salary.dto.UpdateSalaryDetailsRequest;
import com.esd.salary.service.FacultySalaryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminFacultySalaryController {

    private final FacultySalaryService salaryService;

    public AdminFacultySalaryController(FacultySalaryService salaryService) {
        this.salaryService = salaryService;
    }

    @GetMapping("/departments")
    public ResponseEntity<List<DepartmentResponse>> listDepartments() {
        return ResponseEntity.ok(salaryService.listDepartments());
    }

    @GetMapping("/faculty")
    public ResponseEntity<List<FacultySalaryResponse>> listFaculty(
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String payMonth) {
        return ResponseEntity.ok(salaryService.listFaculty(departmentId, search, payMonth));
    }

    @PutMapping("/faculty/{employeeId}/salary")
    public ResponseEntity<FacultySalaryResponse> updateSalaryDetails(
            @PathVariable Long employeeId,
            @Valid @RequestBody UpdateSalaryDetailsRequest request) {
        return ResponseEntity.ok(salaryService.updateFacultySalaryDetails(employeeId, request));
    }

    @PostMapping("/disbursements")
    public ResponseEntity<BatchDisbursementResult> disburseSalaries(
            @Valid @RequestBody DisburseSalaryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(salaryService.disburseSalaries(request));
    }

    @GetMapping("/disbursements")
    public ResponseEntity<List<DisbursementResponse>> listDisbursements(
            @RequestParam(required = false) String payMonth,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long employeeId) {
        return ResponseEntity.ok(salaryService.listDisbursements(payMonth, departmentId, employeeId));
    }

    @PutMapping("/disbursements/{id}")
    public ResponseEntity<DisbursementResponse> updateDisbursement(
            @PathVariable Long id,
            @Valid @RequestBody UpdateDisbursementRequest request) {
        return ResponseEntity.ok(salaryService.updateDisbursement(id, request));
    }

    @DeleteMapping("/disbursements/{id}")
    public ResponseEntity<Void> deleteDisbursement(@PathVariable Long id) {
        salaryService.deleteDisbursement(id);
        return ResponseEntity.noContent().build();
    }
}
