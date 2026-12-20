package com.coffeehub.repository;

import com.coffeehub.specification.filter.EmployeeRequestFilter;

/** Test-only bridge to the package-private query builders, so a test outside the package can validate the HQL. */
public final class EmployeeSearchRepositoryImplAccess {

    private EmployeeSearchRepositoryImplAccess() {
    }

    public static String pageHql(EmployeeRequestFilter filter) {
        return EmployeeSearchRepositoryImpl.pageHql(filter);
    }

    public static String countHql(EmployeeRequestFilter filter) {
        return EmployeeSearchRepositoryImpl.countHql(filter);
    }
}
