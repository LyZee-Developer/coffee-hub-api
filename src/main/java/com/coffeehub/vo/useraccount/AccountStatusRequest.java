package com.coffeehub.vo.useraccount;

import com.coffeehub.constant.UserAccountConstant;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Body of {@code PATCH /employees/{employeeId}/user-account/status}: {@code false} switches the login off. */
@Getter
@Setter
@NoArgsConstructor
public class AccountStatusRequest {

    @NotNull(message = UserAccountConstant.ENABLED_REQUIRED)
    private Boolean enabled;
}
