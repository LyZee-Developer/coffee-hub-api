package com.coffeehub.service.impl.businesssettings;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.coffeehub.constant.RoleConstant;
import com.coffeehub.dto.BusinessSettingsResponse;
import com.coffeehub.enumeration.Gender;
import com.coffeehub.enumeration.TaxMode;
import com.coffeehub.exception.ResourceNotFoundException;
import com.coffeehub.model.BusinessSettings;
import com.coffeehub.model.Employee;
import com.coffeehub.model.Role;
import com.coffeehub.repository.BusinessSettingsRepository;
import com.coffeehub.repository.EmployeeRepository;
import com.coffeehub.vo.businesssettings.BusinessSettingsRequest;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class BusinessSettingsServiceImplTest {

    @Mock
    private BusinessSettingsRepository repository;

    @InjectMocks
    private BusinessSettingsServiceImpl service;

    /** Built with setters, the way Jackson fills it from JSON (so the text is trimmed the same way). */
    private static BusinessSettingsRequest request() {
        BusinessSettingsRequest request = new BusinessSettingsRequest();
        request.setName("  ហាងកាហ្វេ ");
        request.setNameEn("Coffee Hub");
        request.setLegalName("  ");
        request.setTaxNumber(null);
        request.setPhone("012 345 678");
        request.setAddress(null);
        request.setLogoUrl("https://example.com/logo.png");
        request.setBaseCurrency("KHR");
        request.setTaxMode(TaxMode.INCLUSIVE);
        request.setDefaultTaxRate(new BigDecimal("7.5"));
        request.setKhrRounding(500);
        request.setDefaultLanguage("en");
        request.setReceiptHeader("Welcome");
        request.setReceiptFooter("Thank you");
        return request;
    }

    // --- get ------------------------------------------------------------------------------------

    @Test
    void get_noRowYet_throwsNotFound() {
        when(repository.findById(BusinessSettings.SINGLE_ROW_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get()).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void get_rowCreatedByTheInstallation_hasNullUsernames() {
        BusinessSettings settings = new BusinessSettings("ហាងកាហ្វេ");
        when(repository.findById(BusinessSettings.SINGLE_ROW_ID)).thenReturn(Optional.of(settings));

        BusinessSettingsResponse response = service.get();

        assertThat(response.getName()).isEqualTo("ហាងកាហ្វេ");
        assertThat(response.getBaseCurrency()).isEqualTo("USD");
        assertThat(response.getCreatedBy()).isNull();
        assertThat(response.getUpdatedBy()).isNull();
    }

    @Test
    void get_returnsTheUsernamesAndUtcTimes() {
        BusinessSettings settings = new BusinessSettings("ហាងកាហ្វេ");
        ReflectionTestUtils.setField(settings, "createdAt", LocalDateTime.of(2026, 12, 20, 10, 20, 24));
        ReflectionTestUtils.setField(settings, "createdBy", "sokha");
        ReflectionTestUtils.setField(settings, "updatedAt", LocalDateTime.of(2026, 12, 21, 8, 0, 0));
        ReflectionTestUtils.setField(settings, "updatedBy", "dara");
        when(repository.findById(BusinessSettings.SINGLE_ROW_ID)).thenReturn(Optional.of(settings));

        BusinessSettingsResponse response = service.get();

        assertThat(response.getCreatedAt()).hasToString("2026-12-20T10:20:24Z");
        assertThat(response.getUpdatedAt()).hasToString("2026-12-21T08:00:00Z");
        assertThat(response.getCreatedBy()).isEqualTo("sokha");
        assertThat(response.getUpdatedBy()).isEqualTo("dara");
    }

    // --- save -----------------------------------------------------------------------------------

    @Test
    void save_noRowYet_createsRowOne() {
        when(repository.findById(BusinessSettings.SINGLE_ROW_ID)).thenReturn(Optional.empty());
        when(repository.saveAndFlush(any(BusinessSettings.class))).thenAnswer(call -> call.getArgument(0));

        service.save(request());

        ArgumentCaptor<BusinessSettings> captor = ArgumentCaptor.forClass(BusinessSettings.class);
        verify(repository).saveAndFlush(captor.capture());
        assertThat(captor.getValue().getId()).isEqualTo(BusinessSettings.SINGLE_ROW_ID);
    }

    @Test
    void save_rowExists_updatesTheSameRow() {
        BusinessSettings existing = new BusinessSettings("old name");
        when(repository.findById(BusinessSettings.SINGLE_ROW_ID)).thenReturn(Optional.of(existing));
        when(repository.saveAndFlush(existing)).thenReturn(existing);

        service.save(request());

        assertThat(existing.getName()).isEqualTo("ហាងកាហ្វេ"); // the request's setter trims; the service copies as is
    }

    @Test
    void save_copiesEveryFieldToTheEntityAndTheResponse() {
        when(repository.findById(BusinessSettings.SINGLE_ROW_ID)).thenReturn(Optional.empty());
        when(repository.saveAndFlush(any(BusinessSettings.class))).thenAnswer(call -> call.getArgument(0));

        BusinessSettingsResponse response = service.save(request());

        assertThat(response.getName()).isEqualTo("ហាងកាហ្វេ");
        assertThat(response.getNameEn()).isEqualTo("Coffee Hub");
        assertThat(response.getLegalName()).isNull(); // "  " was trimmed to null by the request setter
        assertThat(response.getTaxNumber()).isNull();
        assertThat(response.getPhone()).isEqualTo("012 345 678");
        assertThat(response.getAddress()).isNull();
        assertThat(response.getLogoUrl()).isEqualTo("https://example.com/logo.png");
        assertThat(response.getBaseCurrency()).isEqualTo("KHR");
        assertThat(response.getTaxMode()).isEqualTo(TaxMode.INCLUSIVE);
        assertThat(response.getDefaultTaxRate()).isEqualByComparingTo("7.50");
        assertThat(response.getDefaultTaxRate().scale()).isEqualTo(2);
        assertThat(response.getKhrRounding()).isEqualTo(500);
        assertThat(response.getDefaultLanguage()).isEqualTo("en");
        assertThat(response.getReceiptHeader()).isEqualTo("Welcome");
        assertThat(response.getReceiptFooter()).isEqualTo("Thank you");
    }

    // --- exists ---------------------------------------------------------------------------------

    @Test
    void exists_asksTheRepositoryForRowOne() {
        when(repository.existsById(BusinessSettings.SINGLE_ROW_ID)).thenReturn(true);

        assertThat(service.exists()).isTrue();
    }
}
