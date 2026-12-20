package com.coffeehub.service;

import com.coffeehub.dto.BusinessSettingsResponse;
import com.coffeehub.vo.businesssettings.BusinessSettingsRequest;

public interface BusinessSettingsService {

    BusinessSettingsResponse get();
    boolean exists();
    BusinessSettingsResponse save(BusinessSettingsRequest request);
}
