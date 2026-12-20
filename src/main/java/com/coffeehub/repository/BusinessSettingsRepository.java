package com.coffeehub.repository;

import com.coffeehub.model.BusinessSettings;
import org.springframework.data.jpa.repository.JpaRepository;

/** The table has one row: read it with {@code findById(BusinessSettings.SINGLE_ROW_ID)}. */
public interface BusinessSettingsRepository extends JpaRepository<BusinessSettings, Short> {
}
