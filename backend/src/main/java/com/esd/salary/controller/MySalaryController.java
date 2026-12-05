package com.esd.salary.controller;

import com.esd.salary.dto.DisbursementResponse;
import com.esd.salary.service.FacultySalaryService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/my-salary")
public class MySalaryController {

    private final FacultySalaryService salaryService;

    public MySalaryController(FacultySalaryService salaryService) {
        this.salaryService = salaryService;
    }

    @GetMapping("/disbursements")
    public ResponseEntity<List<DisbursementResponse>> myDisbursements() {
        return ResponseEntity.ok(salaryService.getMyDisbursements());
    }

    @GetMapping("/disbursements/{id}")
    public ResponseEntity<DisbursementResponse> myDisbursementById(@PathVariable Long id) {
        return ResponseEntity.ok(salaryService.getMyDisbursementById(id));
    }
}
