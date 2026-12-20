package com.coffeehub.repository;

import com.coffeehub.specification.filter.EmployeeRequestFilter;
import com.coffeehub.view.EmployeeRow;
import org.springframework.data.domain.Page;

/** Filtered, sorted, paged employee list of one business (db-design 4). Implemented by hand: dynamic filters. */
public interface EmployeeSearchRepository {

    Page<EmployeeRow> search(Long businessId, EmployeeRequestFilter filter);
}
