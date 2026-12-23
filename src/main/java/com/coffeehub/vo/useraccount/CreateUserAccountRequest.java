package com.coffeehub.vo.useraccount;

import com.coffeehub.constant.UserAccountConstant;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Body of {@code POST /employees/{employeeId}/user-account}. The username is saved in lower case by the entity.
 * "Not the same as the username" and the 72-byte limit are checked in {@code UserAccountServiceImpl}.
 */
@Getter
@Setter
@NoArgsConstructor
public class CreateUserAccountRequest {

    @NotBlank(message = UserAccountConstant.USERNAME_REQUIRED)
    @Pattern(regexp = UserAccountConstant.USERNAME_REGEX, message = UserAccountConstant.USERNAME_INVALID)
    private String username;

    @NotBlank(message = UserAccountConstant.PASSWORD_REQUIRED)
    @Size(min = UserAccountConstant.PASSWORD_MIN_LENGTH, max = UserAccountConstant.PASSWORD_MAX_LENGTH,
            message = UserAccountConstant.PASSWORD_LENGTH)
    private String password;

    @Override
    public String toString() {
        return "CreateUserAccountRequest[]"; // never print the password
    }
}
