package com.coffeehub.specification.filter;

import com.coffeehub.constant.BranchConstant;
import com.coffeehub.enumeration.BranchSortField;
import com.coffeehub.enumeration.BranchStatus;
import com.coffeehub.util.PaginationUtils;
import com.coffeehub.util.StringUtils;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Query parameters of {@code GET /api/v1/branches} (contract 4.1), with the defaults applied: page 0, size 20,
 * sort {@code name,asc}. {@code search} is trimmed; blank means no search.
 */
public record BranchRequestFilter(
        @Min(value = 0, message = BranchConstant.PAGE_INVALID) Integer page,
        @Min(value = 1, message = BranchConstant.SIZE_INVALID)
        @Max(value = 100, message = BranchConstant.SIZE_INVALID) Integer size,
        @Pattern(regexp = BranchConstant.SORT_REGEX, message = BranchConstant.SORT_INVALID) String sort,
        @Size(max = 100, message = BranchConstant.SEARCH_TOO_LONG) String search,
        BranchStatus status) {

    public static final String DEFAULT_SORT = "name,asc";

    public BranchRequestFilter {
        page = page == null ? 0 : page;
        size = size == null ? 20 : size;
        sort = sort == null || sort.isBlank() ? DEFAULT_SORT : sort;
        search = StringUtils.stripToNull(search);
    }

    /** Only meaningful once the filter has been validated. */
    public BranchSortField sortField() {
        return BranchSortField.fromKey(PaginationUtils.parseSort(sort).field());
    }

    public boolean descending() {
        return PaginationUtils.parseSort(sort).descending();
    }
}
