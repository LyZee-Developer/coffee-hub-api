package com.coffeehub.dto;

import com.coffeehub.enumeration.Gender;
import com.coffeehub.model.Employee;
import com.coffeehub.util.DateUtils;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Contract 4 "EmployeeResponse": the same object for the list and for one employee. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EmployeeResponse {

    private Long id;
    private String employeeCode;
    private String fullName;
    private String fullNameEn;
    private Gender gender;
    private LocalDate dateOfBirth;
    private String cardIdentityNo;
    private String phone1;
    private String phone2;
    private String address;
    private String jobTitle;
    private LocalDate hireDate;
    private LocalDate endDate;
    private RoleSummary role;
    private List<BranchSummary> branches;
    private boolean hasLogin;
    private String username;
    private boolean active;
    private Instant createdAt;
    private String createdBy;
    private Instant updatedAt;
    private String updatedBy;

    /**
     * @param branches the employee's active branches (empty for an OWNER)
     * @param username the login name, or null when the employee has no login
     */
    public static EmployeeResponse from(Employee employee, List<BranchSummary> branches, String username) {
        return new EmployeeResponse(
                employee.getId(),
                employee.getEmployeeCode(),
                employee.getFullName(),
                employee.getFullNameEn(),
                employee.getGender(),
                employee.getDateOfBirth(),
                employee.getCardIdentityNo(),
                employee.getPhone1(),
                employee.getPhone2(),
                employee.getAddress(),
                employee.getJobTitle(),
                employee.getHireDate(),
                employee.getEndDate(),
                RoleSummary.from(employee.getRole()),
                branches,
                username != null,
                username,
                employee.isActive(),
                DateUtils.toUtcInstant(employee.getCreatedAt()),
                employee.getCreatedBy(),
                DateUtils.toUtcInstant(employee.getUpdatedAt()),
                employee.getUpdatedBy());
    }
}
