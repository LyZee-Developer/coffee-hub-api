package com.coffeehub.specification.filter;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class EmployeeRequestFilter {

    private String q;
    private Long roleId;
    private Long branchId;
    private Boolean hasLogin;
    private Boolean active = true;

    public void setActive(Boolean active) {
        this.active = active == null || active;
    }
}
