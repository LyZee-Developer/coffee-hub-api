package com.coffeehub.specification.filter;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Query parameters of {@code GET /permissions}; every one is optional. */
@Getter
@Setter
@NoArgsConstructor
public class PermissionRequestFilter {

    private String q;
    private Boolean active = true;

    /** Lists show active rows unless the caller asks for inactive ones; an empty {@code ?active=} also means active. */
    public void setActive(Boolean active) {
        this.active = active == null || active;
    }
}
