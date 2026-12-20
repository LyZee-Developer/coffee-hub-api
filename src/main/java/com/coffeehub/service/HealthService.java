package com.coffeehub.service;

import com.coffeehub.dto.HealthResponse;

public interface HealthService {

    /** Checks the API and its database; never throws. */
    HealthResponse check();
}
