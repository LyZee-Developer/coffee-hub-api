package com.coffeehub.vo.useraccount;

import com.coffeehub.constant.UserAccountConstant;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ResetPasswordRequest {

    @NotBlank(message = UserAccountConstant.PASSWORD_REQUIRED)
    @Size(min = UserAccountConstant.PASSWORD_MIN_LENGTH, max = UserAccountConstant.PASSWORD_MAX_LENGTH,
            message = UserAccountConstant.PASSWORD_LENGTH)
    private String newPassword;

    @Override
    public String toString() {
        return "ResetPasswordRequest[]"; // never print the password
    }
}
