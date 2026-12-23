package com.coffeehub.vo.employee;

import com.coffeehub.constant.EmployeeConstant;
import com.coffeehub.enumeration.Gender;
import com.coffeehub.util.StringUtils;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class EmployeeRequest {

    @NotBlank(message = EmployeeConstant.FULL_NAME_REQUIRED)
    @Size(max = 150, message = EmployeeConstant.TOO_LONG)
    private String fullName;

    @Size(max = 150, message = EmployeeConstant.TOO_LONG)
    private String fullNameEn;

    @NotNull(message = EmployeeConstant.GENDER_REQUIRED)
    private Gender gender;

    @Past(message = EmployeeConstant.DATE_OF_BIRTH_IN_PAST)
    private LocalDate dateOfBirth;

    @Size(max = 30, message = EmployeeConstant.TOO_LONG)
    private String cardIdentityNo;

    @Size(max = 32, message = EmployeeConstant.TOO_LONG)
    private String phone1;

    @Size(max = 32, message = EmployeeConstant.TOO_LONG)
    private String phone2;

    @Size(max = 255, message = EmployeeConstant.TOO_LONG)
    private String address;

    @Size(max = 80, message = EmployeeConstant.TOO_LONG)
    private String jobTitle;

    private LocalDate hireDate;

    private LocalDate endDate;

    @NotNull(message = EmployeeConstant.ROLE_REQUIRED)
    private Long roleId;

    private List<Long> branchIds;
}
