package com.coffeehub.specification.filter;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class BranchRequestFilter {

    private String q;
    private Boolean active = true;

    public void setActive(Boolean active) {
        this.active = active == null || active;
    }
}
