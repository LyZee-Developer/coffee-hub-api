package com.coffeehub.dto;

import com.coffeehub.model.Employee;
import com.coffeehub.model.UserAccount;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UserPermissionsResponse {

    private Long userAccountId;
    private Long employeeId;
    private String username;
    private String fullName;
    private String fullNameEn;
    private String roleCode;
    private boolean allPermissions;
    private List<String> permissionCodes;
    private List<String> roleAllowedCodes;
    private List<String> allowedCodes;

    public static UserPermissionsResponse withLists(UserAccount account, List<String> permissionCodes,
            List<String> roleAllowedCodes, List<String> allowedCodes) {
        return of(account, false, permissionCodes, roleAllowedCodes, allowedCodes);
    }

    public static UserPermissionsResponse withEverything(UserAccount account, List<String> allCodes) {
        return of(account, true, allCodes, allCodes, allCodes);
    }

    private static UserPermissionsResponse of(UserAccount account, boolean allPermissions,
            List<String> permissionCodes, List<String> roleAllowedCodes, List<String> allowedCodes) {
        Employee employee = account.getEmployee();
        return new UserPermissionsResponse(
                account.getId(),
                employee.getId(),
                account.getUsername(),
                employee.getFullName(),
                employee.getFullNameEn(),
                employee.getRoleCode(),
                allPermissions,
                permissionCodes,
                roleAllowedCodes,
                allowedCodes);
    }
}
