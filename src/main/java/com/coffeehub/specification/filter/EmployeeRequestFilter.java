package com.coffeehub.specification.filter;

import com.coffeehub.constant.EmployeeConstant;
import com.coffeehub.enumeration.EmployeeRole;
import com.coffeehub.enumeration.EmployeeSortField;
import com.coffeehub.enumeration.EmployeeStatus;
import com.coffeehub.util.PaginationUtils;
import com.coffeehub.util.StringUtils;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Query parameters of {@code GET /api/v1/employees} (contract 3.2), with the defaults applied: page 0, size 20,
 * sort {@code fullName,asc}. {@code search} is trimmed; blank means no search.
 */
public record EmployeeRequestFilter(
        @Min(value = 0, message = EmployeeConstant.PAGE_INVALID) Integer page,
        @Min(value = 1, message = EmployeeConstant.SIZE_INVALID)
        @Max(value = 100, message = EmployeeConstant.SIZE_INVALID) Integer size,
        @Pattern(regexp = "^(fullName|email|role|createdAt)(,(asc|desc))?$", message = EmployeeConstant.SORT_INVALID)
        String sort,
        @Size(max = 100, message = EmployeeConstant.SEARCH_TOO_LONG) String search,
        EmployeeRole role,
        @Positive(message = EmployeeConstant.FILTER_ID_INVALID) Long branchId,
        EmployeeStatus status) {

    public static final String DEFAULT_SORT = "fullName,asc";

    public EmployeeRequestFilter {
        page = page == null ? 0 : page;
        size = size == null ? 20 : size;
        sort = sort == null || sort.isBlank() ? DEFAULT_SORT : sort;
        search = StringUtils.stripToNull(search);
    }

    /** Only meaningful once the filter has been validated. */
    public EmployeeSortField sortField() {
        return EmployeeSortField.fromKey(PaginationUtils.parseSort(sort).field());
    }

    public boolean descending() {
        return PaginationUtils.parseSort(sort).descending();
    }
}
