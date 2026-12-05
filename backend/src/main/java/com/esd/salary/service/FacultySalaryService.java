package com.esd.salary.service;

import com.esd.salary.dto.BatchDisbursementResult;
import com.esd.salary.dto.DepartmentResponse;
import com.esd.salary.dto.DisburseSalaryRequest;
import com.esd.salary.dto.DisbursementResponse;
import com.esd.salary.dto.FacultySalaryResponse;
import com.esd.salary.dto.UpdateDisbursementRequest;
import com.esd.salary.dto.UpdateSalaryDetailsRequest;
import com.esd.salary.entity.Employee;
import com.esd.salary.entity.EmployeeSalary;
import com.esd.salary.exception.BusinessValidationException;
import com.esd.salary.exception.DuplicateDisbursementException;
import com.esd.salary.exception.ForbiddenAccessException;
import com.esd.salary.exception.ResourceNotFoundException;
import com.esd.salary.repository.DepartmentRepository;
import com.esd.salary.repository.EmployeeRepository;
import com.esd.salary.repository.EmployeeSalaryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class FacultySalaryService {

    private static final BigDecimal MAX_SALARY = new BigDecimal("10000000.00");

    private final DepartmentRepository departmentRepository;
    private final EmployeeRepository employeeRepository;
    private final EmployeeSalaryRepository salaryRepository;
    private final CurrentEmployeeResolver employeeResolver;

    public FacultySalaryService(DepartmentRepository departmentRepository,
                                EmployeeRepository employeeRepository,
                                EmployeeSalaryRepository salaryRepository,
                                CurrentEmployeeResolver employeeResolver) {
        this.departmentRepository = departmentRepository;
        this.employeeRepository = employeeRepository;
        this.salaryRepository = salaryRepository;
        this.employeeResolver = employeeResolver;
    }

    @Transactional(readOnly = true)
    public List<DepartmentResponse> listDepartments() {
        employeeResolver.requireAccountsAdmin();
        return departmentRepository.findAll().stream()
                .sorted(Comparator.comparing(d -> d.getName().toLowerCase()))
                .map(d -> new DepartmentResponse(d.getDepartmentId(), d.getName(), d.getCapacity()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FacultySalaryResponse> listFaculty(Long departmentId, String search, String payMonth) {
        employeeResolver.requireAccountsAdmin();

        String normalizedMonth = StringUtils.hasText(payMonth)
                ? validatePayMonth(payMonth.trim())
                : YearMonth.now().toString();

        Set<Long> paidIds = salaryRepository.findByPayMonth(normalizedMonth).stream()
                .map(s -> s.getEmployee().getEmployeeId())
                .collect(Collectors.toSet());

        Map<Long, EmployeeSalary> latestByEmployee = new LinkedHashMap<>();
        for (EmployeeSalary s : salaryRepository.findAllDetailed()) {
            latestByEmployee.putIfAbsent(s.getEmployee().getEmployeeId(), s);
        }

        String term = StringUtils.hasText(search) ? search.trim().toLowerCase() : null;

        return employeeRepository.findAllWithDepartment().stream()
                .filter(e -> departmentId == null || e.getDepartment().getDepartmentId().equals(departmentId))
                .filter(e -> term == null
                        || e.getFullName().toLowerCase().contains(term)
                        || e.getEmail().toLowerCase().contains(term)
                        || e.getTitle().toLowerCase().contains(term)
                        || e.getDepartment().getName().toLowerCase().contains(term))
                .map(e -> {
                    EmployeeSalary latest = latestByEmployee.get(e.getEmployeeId());
                    return new FacultySalaryResponse(
                            e.getEmployeeId(),
                            e.getFirstName(),
                            e.getLastName(),
                            e.getFullName(),
                            e.getEmail(),
                            e.getTitle(),
                            e.getPhotographPath(),
                            e.getBaseSalary(),
                            e.getRole(),
                            Boolean.TRUE.equals(e.getActive()),
                            e.getDepartment().getDepartmentId(),
                            e.getDepartment().getName(),
                            paidIds.contains(e.getEmployeeId()),
                            latest != null ? latest.getPaymentDate() : null,
                            latest != null ? latest.getAmount() : null
                    );
                })
                .toList();
    }

    @Transactional
    public FacultySalaryResponse updateFacultySalaryDetails(Long employeeId, UpdateSalaryDetailsRequest request) {
        employeeResolver.requireAccountsAdmin();

        Employee employee = employeeRepository.findByIdWithDepartment(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Faculty/employee not found with ID: " + employeeId));

        employee.setBaseSalary(request.baseSalary());
        employee.setTitle(request.title().trim());
        employee.setActive(request.active());

        Employee saved = employeeRepository.save(employee);
        List<EmployeeSalary> history = salaryRepository.findByEmployeeIdDetailed(saved.getEmployeeId());
        EmployeeSalary latest = history.isEmpty() ? null : history.get(0);

        return new FacultySalaryResponse(
                saved.getEmployeeId(),
                saved.getFirstName(),
                saved.getLastName(),
                saved.getFullName(),
                saved.getEmail(),
                saved.getTitle(),
                saved.getPhotographPath(),
                saved.getBaseSalary(),
                saved.getRole(),
                Boolean.TRUE.equals(saved.getActive()),
                saved.getDepartment().getDepartmentId(),
                saved.getDepartment().getName(),
                false,
                latest != null ? latest.getPaymentDate() : null,
                latest != null ? latest.getAmount() : null
        );
    }

    @Transactional
    public BatchDisbursementResult disburseSalaries(DisburseSalaryRequest request) {
        Employee admin = employeeResolver.requireAccountsAdmin();
        String payMonth = validatePayMonth(request.payMonth().trim());

        List<Long> uniqueIds = new ArrayList<>(new LinkedHashSet<>(request.employeeIds()));
        if (uniqueIds.isEmpty()) {
            throw new BusinessValidationException("At least one faculty member must be selected.");
        }

        List<Employee> targets = employeeRepository.findAllByIdInWithDepartment(uniqueIds);
        Map<Long, Employee> byId = targets.stream()
                .collect(Collectors.toMap(Employee::getEmployeeId, e -> e));

        List<Long> missingIds = uniqueIds.stream()
                .filter(id -> !byId.containsKey(id))
                .toList();
        if (!missingIds.isEmpty()) {
            throw new ResourceNotFoundException("Faculty ID(s) not found: " + missingIds);
        }

        // Prevent disbursing to inactive employees
        List<String> inactiveNames = uniqueIds.stream()
                .map(byId::get)
                .filter(e -> !Boolean.TRUE.equals(e.getActive()))
                .map(Employee::getFullName)
                .toList();
        if (!inactiveNames.isEmpty()) {
            throw new BusinessValidationException(
                    "Cannot disburse salary to inactive employee(s): " + String.join(", ", inactiveNames));
        }

        // Prevent self-disbursement by the logged-in Accounts officer
        if (byId.containsKey(admin.getEmployeeId())) {
            throw new BusinessValidationException(
                    "Accounts officer cannot disburse their own salary in the same batch.");
        }

        // Check duplicate disbursement for the same payMonth
        List<EmployeeSalary> existing = salaryRepository.findExistingForMonth(uniqueIds, payMonth);
        if (!existing.isEmpty()) {
            String names = existing.stream()
                    .map(s -> s.getEmployee().getFullName())
                    .distinct()
                    .collect(Collectors.joining(", "));
            throw new DuplicateDisbursementException(
                    "Salary has already been disbursed for " + payMonth + " for: " + names);
        }

        Map<Long, BigDecimal> customAmounts = request.customAmounts() != null
                ? request.customAmounts()
                : Map.of();

        List<EmployeeSalary> toSave = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (Long id : uniqueIds) {
            Employee faculty = byId.get(id);
            BigDecimal amount = customAmounts.getOrDefault(id, faculty.getBaseSalary());
            if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0 || amount.compareTo(MAX_SALARY) > 0) {
                throw new BusinessValidationException(
                        "Invalid disbursement amount for " + faculty.getFullName()
                                + ". Amount must be between 1.00 and 10,000,000.00.");
            }

            EmployeeSalary record = new EmployeeSalary();
            record.setEmployee(faculty);
            record.setDisbursedBy(admin);
            record.setPayMonth(payMonth);
            record.setPaymentDate(request.paymentDate());
            record.setAmount(amount);
            record.setDescription(request.description().trim());
            toSave.add(record);
            totalAmount = totalAmount.add(amount);
        }

        List<EmployeeSalary> saved = salaryRepository.saveAll(toSave);
        List<DisbursementResponse> responses = saved.stream()
                .map(this::toDisbursementResponse)
                .toList();

        return new BatchDisbursementResult(payMonth, responses.size(), totalAmount, responses);
    }

    @Transactional(readOnly = true)
    public List<DisbursementResponse> listDisbursements(String payMonth, Long departmentId, Long employeeId) {
        employeeResolver.requireAccountsAdmin();
        String monthFilter = StringUtils.hasText(payMonth) ? validatePayMonth(payMonth.trim()) : null;

        return salaryRepository.findAllDetailed().stream()
                .filter(s -> monthFilter == null || s.getPayMonth().equals(monthFilter))
                .filter(s -> departmentId == null
                        || s.getEmployee().getDepartment().getDepartmentId().equals(departmentId))
                .filter(s -> employeeId == null || s.getEmployee().getEmployeeId().equals(employeeId))
                .map(this::toDisbursementResponse)
                .toList();
    }

    @Transactional
    public DisbursementResponse updateDisbursement(Long id, UpdateDisbursementRequest request) {
        employeeResolver.requireAccountsAdmin();

        EmployeeSalary record = salaryRepository.findByIdDetailed(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Salary disbursement record not found with ID: " + id));

        record.setAmount(request.amount());
        record.setPaymentDate(request.paymentDate());
        record.setDescription(request.description().trim());

        EmployeeSalary saved = salaryRepository.save(record);
        return toDisbursementResponse(saved);
    }

    @Transactional
    public void deleteDisbursement(Long id) {
        employeeResolver.requireAccountsAdmin();

        EmployeeSalary record = salaryRepository.findByIdDetailed(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Salary disbursement record not found with ID: " + id));

        salaryRepository.delete(record);
    }

    @Transactional(readOnly = true)
    public List<DisbursementResponse> getMyDisbursements() {
        Employee current = employeeResolver.requireCurrentEmployee();
        return salaryRepository.findByEmployeeIdDetailed(current.getEmployeeId()).stream()
                .map(this::toDisbursementResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public DisbursementResponse getMyDisbursementById(Long id) {
        Employee current = employeeResolver.requireCurrentEmployee();
        EmployeeSalary record = salaryRepository.findByIdDetailed(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Salary disbursement record not found with ID: " + id));

        boolean isOwner = record.getEmployee().getEmployeeId().equals(current.getEmployeeId());
        if (!isOwner) {
            throw new ForbiddenAccessException(
                    "You are not authorized to view another employee's salary record.");
        }
        return toDisbursementResponse(record);
    }

    private String validatePayMonth(String payMonth) {
        try {
            return YearMonth.parse(payMonth).toString();
        } catch (DateTimeParseException ex) {
            throw new BusinessValidationException("Invalid pay month '" + payMonth + "'. Expected YYYY-MM.");
        }
    }

    private DisbursementResponse toDisbursementResponse(EmployeeSalary s) {
        Employee emp = s.getEmployee();
        Employee admin = s.getDisbursedBy();
        return new DisbursementResponse(
                s.getId(),
                emp.getEmployeeId(),
                emp.getFullName(),
                emp.getEmail(),
                emp.getTitle(),
                emp.getDepartment().getName(),
                s.getPayMonth(),
                s.getPaymentDate(),
                s.getAmount(),
                s.getDescription(),
                admin != null ? admin.getFullName() : "System",
                admin != null ? admin.getEmail() : null,
                s.getCreatedAt(),
                s.getUpdatedAt()
        );
    }
}
