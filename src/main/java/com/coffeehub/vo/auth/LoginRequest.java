package com.coffeehub.vo.auth;

import com.coffeehub.constant.AuthConstant;
import com.coffeehub.util.StringUtils;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class LoginRequest {

    @NotBlank(message = AuthConstant.USERNAME_REQUIRED)
    private String username;

    @NotBlank(message = AuthConstant.PASSWORD_REQUIRED)
    @Size(max = AuthConstant.PASSWORD_MAX_LENGTH, message = AuthConstant.PASSWORD_TOO_LONG)
    private String password;

    @Override
    public String toString() {
        return "LoginRequest[]"; // never print credentials
    }
}
