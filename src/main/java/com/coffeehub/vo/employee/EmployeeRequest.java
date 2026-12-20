package com.coffeehub.vo.employee;

import com.coffeehub.constant.AuthConstant;
import com.coffeehub.constant.EmployeeConstant;
import com.coffeehub.vo.validation.MaxUtf8Bytes;
import com.coffeehub.enumeration.EmployeeRole;
import com.coffeehub.util.StringUtils;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Request bodies of {@code /api/v1/employees}; this interface is only a namespace. Text fields are trimmed
 * before validation (contract 3.4); passwords never are. Rules that depend on the record (OWNER or not) or on the
 * database are checked in the service.
 */
public interface EmployeeRequest {

    record Create(
            @NotBlank(message = EmployeeConstant.FULL_NAME_REQUIRED)
            @Size(max = 150, message = EmployeeConstant.FULL_NAME_TOO_LONG) String fullName,
            @NotBlank(message = EmployeeConstant.EMAIL_REQUIRED)
            @Email(message = EmployeeConstant.EMAIL_INVALID)
            @Size(max = 254, message = EmployeeConstant.EMAIL_INVALID) String email,
            @Size(max = 32, message = EmployeeConstant.PHONE_TOO_LONG) String phone,
            @NotNull(message = EmployeeConstant.ROLE_REQUIRED) EmployeeRole role,
            @NotEmpty(message = EmployeeConstant.BRANCHES_REQUIRED)
            List<@NotNull(message = EmployeeConstant.BRANCH_INVALID) @Positive(message = EmployeeConstant.BRANCH_INVALID) Long> branchIds,
            @NotBlank(message = EmployeeConstant.TEMP_PASSWORD_REQUIRED)
            @Size(min = 8, message = EmployeeConstant.TEMP_PASSWORD_LENGTH)
            @MaxUtf8Bytes(value = 72, message = AuthConstant.PASSWORD_TOO_LONG_BYTES) String temporaryPassword)
            implements EmployeeRequest {

        public Create {
            fullName = StringUtils.strip(fullName);
            email = StringUtils.strip(email);
            phone = StringUtils.stripToNull(phone);
        }

        @Override
        public String toString() {
            return "Create[]"; // holds a password
        }
    }

    record Update(
            @NotBlank(message = EmployeeConstant.FULL_NAME_REQUIRED)
            @Size(max = 150, message = EmployeeConstant.FULL_NAME_TOO_LONG) String fullName,
            @NotBlank(message = EmployeeConstant.EMAIL_REQUIRED)
            @Email(message = EmployeeConstant.EMAIL_INVALID)
            @Size(max = 254, message = EmployeeConstant.EMAIL_INVALID) String email,
            @Size(max = 32, message = EmployeeConstant.PHONE_TOO_LONG) String phone,
            @NotNull(message = EmployeeConstant.ROLE_REQUIRED) EmployeeRole role,
            @NotNull(message = EmployeeConstant.BRANCHES_REQUIRED)
            List<@NotNull(message = EmployeeConstant.BRANCH_INVALID) @Positive(message = EmployeeConstant.BRANCH_INVALID) Long> branchIds)
            implements EmployeeRequest {

        public Update {
            fullName = StringUtils.strip(fullName);
            email = StringUtils.strip(email);
            phone = StringUtils.stripToNull(phone);
        }
    }

    record ChangeStatus(@NotNull(message = EmployeeConstant.STATUS_REQUIRED) Boolean active)
            implements EmployeeRequest {
    }

    record ChangeLoginStatus(@NotNull(message = EmployeeConstant.LOGIN_STATUS_REQUIRED) Boolean enabled)
            implements EmployeeRequest {
    }

    record PasswordReset(
            @NotBlank(message = EmployeeConstant.TEMP_PASSWORD_REQUIRED)
            @Size(min = 8, message = EmployeeConstant.TEMP_PASSWORD_LENGTH)
            @MaxUtf8Bytes(value = 72, message = AuthConstant.PASSWORD_TOO_LONG_BYTES) String temporaryPassword)
            implements EmployeeRequest {

        @Override
        public String toString() {
            return "PasswordReset[]";
        }
    }
}
