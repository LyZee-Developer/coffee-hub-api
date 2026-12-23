package com.coffeehub.service;

import com.coffeehub.dto.RoleSummary;
import java.util.List;

public interface RoleService {

    /** Active roles, sorted by code, for pickers (contract 4.0 E1). The full roles API is Phase 3. */
    List<RoleSummary> findOptions();
}
