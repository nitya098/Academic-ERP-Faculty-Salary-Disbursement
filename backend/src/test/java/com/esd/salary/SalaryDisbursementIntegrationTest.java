package com.esd.salary;

import com.esd.salary.entity.Department;
import com.esd.salary.entity.Employee;
import com.esd.salary.entity.EmployeeSalary;
import com.esd.salary.entity.Role;
import com.esd.salary.exception.InvalidGoogleTokenException;
import com.esd.salary.repository.DepartmentRepository;
import com.esd.salary.repository.EmployeeRepository;
import com.esd.salary.repository.EmployeeSalaryRepository;
import com.esd.salary.security.GoogleTokenVerifier;
import com.esd.salary.security.GoogleTokenVerifier.VerifiedGoogleUser;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SalaryDisbursementIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private EmployeeSalaryRepository salaryRepository;

    @MockitoBean
    private GoogleTokenVerifier googleTokenVerifier;

    private Employee accountsAdmin;
    private Employee facultyAsha;
    private Employee facultyVikram;
    private Employee inactiveFaculty;
    private Employee nonAccountsAdmin;
    private EmployeeSalary existingSalaryForAsha;

    @BeforeEach
    void setUp() {
        salaryRepository.deleteAll();
        employeeRepository.deleteAll();
        departmentRepository.deleteAll();

        Department accounts = departmentRepository.save(new Department(null, "Accounts", 10));
        Department cs = departmentRepository.save(new Department(null, "Computer Science", 40));

        accountsAdmin = saveEmployee("Nitya", "Shree", "admin.accounts@gmail.com",
                "Accounts Officer", new BigDecimal("95000.00"), Role.ADMIN, true, accounts);
        facultyAsha = saveEmployee("Asha", "Rao", "asha.faculty@gmail.com",
                "Associate Professor", new BigDecimal("135000.00"), Role.USER, true, cs);
        facultyVikram = saveEmployee("Vikram", "Deshmukh", "vikram@gmail.com",
                "Professor", new BigDecimal("175000.00"), Role.USER, true, cs);
        inactiveFaculty = saveEmployee("Siddharth", "Iyer", "siddharth@gmail.com",
                "Visiting Professor", new BigDecimal("90000.00"), Role.USER, false, cs);
        nonAccountsAdmin = saveEmployee("Rogue", "Admin", "rogue.admin@gmail.com",
                "Department Chair", new BigDecimal("150000.00"), Role.ADMIN, true, cs);

        EmployeeSalary sal = new EmployeeSalary();
        sal.setEmployee(facultyAsha);
        sal.setDisbursedBy(accountsAdmin);
        sal.setPayMonth("2026-11");
        sal.setPaymentDate(LocalDate.of(2026, 11, 30));
        sal.setAmount(new BigDecimal("135000.00"));
        sal.setDescription("Monthly Salary - November 2026");
        existingSalaryForAsha = salaryRepository.save(sal);

        EmployeeSalary vikramSal = new EmployeeSalary();
        vikramSal.setEmployee(facultyVikram);
        vikramSal.setDisbursedBy(accountsAdmin);
        vikramSal.setPayMonth("2026-11");
        vikramSal.setPaymentDate(LocalDate.of(2026, 11, 30));
        vikramSal.setAmount(new BigDecimal("175000.00"));
        vikramSal.setDescription("Monthly Salary - November 2026");
        salaryRepository.save(vikramSal);
    }

    private Employee saveEmployee(String first, String last, String email, String title,
                                  BigDecimal salary, Role role, boolean active, Department dept) {
        Employee e = new Employee();
        e.setFirstName(first);
        e.setLastName(last);
        e.setEmail(email);
        e.setTitle(title);
        e.setBaseSalary(salary);
        e.setRole(role);
        e.setActive(active);
        e.setDepartment(dept);
        return employeeRepository.save(e);
    }

    private String loginWithMockGoogleToken(String token, String email, String name) throws Exception {
        when(googleTokenVerifier.verify(token)).thenReturn(new VerifiedGoogleUser(email, name));
        MvcResult result = mockMvc.perform(post("/api/auth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idToken\":\"" + token + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("accessToken").asText();
    }

    @Test
    void googleLogin_adminAndNormalUser_succeedWithExpectedRoles() throws Exception {
        when(googleTokenVerifier.verify("admin-tok"))
                .thenReturn(new VerifiedGoogleUser("admin.accounts@gmail.com", "Nitya Shree"));

        mockMvc.perform(post("/api/auth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idToken\":\"admin-tok\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.role").value("ADMIN"))
                .andExpect(jsonPath("$.user.departmentName").value("Accounts"))
                .andExpect(jsonPath("$.accessToken").isNotEmpty());

        when(googleTokenVerifier.verify("user-tok"))
                .thenReturn(new VerifiedGoogleUser("asha.faculty@gmail.com", "Asha Rao"));

        mockMvc.perform(post("/api/auth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idToken\":\"user-tok\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.role").value("USER"))
                .andExpect(jsonPath("$.user.departmentName").value("Computer Science"));
    }

    @Test
    void googleLogin_unregisteredOrInactiveOrInvalidToken_returnsStructured4xxNot500() throws Exception {
        when(googleTokenVerifier.verify("unknown-tok"))
                .thenReturn(new VerifiedGoogleUser("stranger@gmail.com", "Stranger"));
        mockMvc.perform(post("/api/auth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idToken\":\"unknown-tok\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        when(googleTokenVerifier.verify("inactive-tok"))
                .thenReturn(new VerifiedGoogleUser("siddharth@gmail.com", "Siddharth"));
        mockMvc.perform(post("/api/auth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idToken\":\"inactive-tok\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        when(googleTokenVerifier.verify("bad-tok"))
                .thenThrow(new InvalidGoogleTokenException("Invalid or expired Google ID token."));
        mockMvc.perform(post("/api/auth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idToken\":\"bad-tok\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_GOOGLE_TOKEN"));

        mockMvc.perform(post("/api/auth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idToken\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.idToken").isNotEmpty());

        mockMvc.perform(post("/api/auth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{bad-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }

    @Test
    void rbac_enforces401ForAnonymousAnd403ForNormalUserAndNonAccountsAdmin() throws Exception {
        mockMvc.perform(get("/api/admin/faculty"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

        String userJwt = loginWithMockGoogleToken("u1", "asha.faculty@gmail.com", "Asha");

        // Normal User cannot access Admin endpoints
        mockMvc.perform(get("/api/admin/faculty")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userJwt))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        mockMvc.perform(post("/api/admin/disbursements")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"employeeIds\":[2],\"payMonth\":\"2026-12\",\"paymentDate\":\"2026-12-05\",\"description\":\"Test\"}"))
                .andExpect(status().isForbidden());

        // Normal User can view own disbursements, not another faculty's
        mockMvc.perform(get("/api/my-salary/disbursements")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].employeeEmail").value("asha.faculty@gmail.com"));

        EmployeeSalary vikramRecord = salaryRepository.findByEmployeeIdDetailed(facultyVikram.getEmployeeId()).get(0);
        mockMvc.perform(get("/api/my-salary/disbursements/" + vikramRecord.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userJwt))
                .andExpect(status().isForbidden());

        // Non-Accounts ADMIN is also rejected by department check
        String nonAccountsJwt = loginWithMockGoogleToken("na1", "rogue.admin@gmail.com", "Rogue");
        mockMvc.perform(get("/api/admin/faculty")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + nonAccountsJwt))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void admin_modifySalaryAndDisburseSingleAndBatch_happyAndErrorFlows() throws Exception {
        String adminJwt = loginWithMockGoogleToken("a1", "admin.accounts@gmail.com", "Nitya");

        // 1. Modify faculty salary details (happy path)
        mockMvc.perform(put("/api/admin/faculty/" + facultyAsha.getEmployeeId() + "/salary")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"baseSalary\":142000.00,\"title\":\"Senior Associate Professor\",\"active\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.baseSalary").value(142000.00))
                .andExpect(jsonPath("$.title").value("Senior Associate Professor"));

        // 2. Validation error on negative salary & type mismatch & 404
        mockMvc.perform(put("/api/admin/faculty/" + facultyAsha.getEmployeeId() + "/salary")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"baseSalary\":-100,\"title\":\"\",\"active\":true}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.baseSalary").isNotEmpty())
                .andExpect(jsonPath("$.fieldErrors.title").isNotEmpty());

        mockMvc.perform(put("/api/admin/faculty/not-a-number/salary")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"baseSalary\":1000,\"title\":\"Prof\",\"active\":true}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("TYPE_MISMATCH"));

        mockMvc.perform(put("/api/admin/faculty/99999/salary")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"baseSalary\":1000,\"title\":\"Prof\",\"active\":true}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));

        // 3. Disburse batch salary for 2026-12 (Asha updated baseSalary + Vikram custom bonus)
        String batchBody = """
                {
                  "employeeIds": [%d, %d],
                  "payMonth": "2026-12",
                  "paymentDate": "2026-12-05",
                  "description": "Monthly Salary - December 2026",
                  "customAmounts": { "%d": 180000.00 }
                }
                """.formatted(facultyAsha.getEmployeeId(), facultyVikram.getEmployeeId(), facultyVikram.getEmployeeId());

        mockMvc.perform(post("/api/admin/disbursements")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(batchBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.disbursedCount").value(2))
                .andExpect(jsonPath("$.totalDisbursedAmount").value(322000.00));

        // 4. Duplicate month disbursement returns 409 Conflict
        mockMvc.perform(post("/api/admin/disbursements")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(batchBody))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_DISBURSEMENT"));

        // 5. Inactive faculty disbursement returns 400 Business Rule Violation
        String inactiveBody = """
                {
                  "employeeIds": [%d],
                  "payMonth": "2026-12",
                  "paymentDate": "2026-12-05",
                  "description": "Invalid inactive disbursement"
                }
                """.formatted(inactiveFaculty.getEmployeeId());
        mockMvc.perform(post("/api/admin/disbursements")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(inactiveBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BUSINESS_RULE_VIOLATION"));

        // 6. Self-disbursement returns 400 Business Rule Violation
        String selfBody = """
                {
                  "employeeIds": [%d],
                  "payMonth": "2026-12",
                  "paymentDate": "2026-12-05",
                  "description": "Self disbursement"
                }
                """.formatted(accountsAdmin.getEmployeeId());
        mockMvc.perform(post("/api/admin/disbursements")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(selfBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BUSINESS_RULE_VIOLATION"));

        // 7. Update and delete existing disbursement record
        mockMvc.perform(put("/api/admin/disbursements/" + existingSalaryForAsha.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":139000.00,\"paymentDate\":\"2026-11-30\",\"description\":\"Updated Nov Salary\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amount").value(139000.00))
                .andExpect(jsonPath("$.description").value("Updated Nov Salary"));

        mockMvc.perform(delete("/api/admin/disbursements/" + existingSalaryForAsha.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt))
                .andExpect(status().isNoContent());

        assertThat(salaryRepository.findById(existingSalaryForAsha.getId())).isEmpty();
    }

    @Test
    void logout_revokesTokenServerSide() throws Exception {
        String userJwt = loginWithMockGoogleToken("u-logout", "asha.faculty@gmail.com", "Asha");

        mockMvc.perform(get("/api/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userJwt))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/logout")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userJwt))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userJwt))
                .andExpect(status().isUnauthorized());
    }
}
