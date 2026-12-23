package com.coffeehub.service.impl.useraccount;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.coffeehub.constant.ErrorCode;
import com.coffeehub.constant.UserAccountConstant;
import com.coffeehub.dto.UserAccountResponse;
import com.coffeehub.enumeration.Gender;
import com.coffeehub.exception.ConflictException;
import com.coffeehub.exception.ResourceNotFoundException;
import com.coffeehub.exception.ValidationFailedException;
import com.coffeehub.model.Employee;
import com.coffeehub.model.Role;
import com.coffeehub.model.UserAccount;
import com.coffeehub.repository.EmployeeRepository;
import com.coffeehub.repository.UserAccountRepository;
import com.coffeehub.vo.useraccount.AccountStatusRequest;
import com.coffeehub.vo.useraccount.CreateUserAccountRequest;
import com.coffeehub.vo.useraccount.ResetPasswordRequest;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserAccountServiceImplTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-23T03:10:00Z"), ZoneOffset.UTC);
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 23, 3, 10);
    /** Made-up test password; never a real one. */
    private static final String TEST_PASSWORD = "test-pass-123";

    @Mock
    private UserAccountRepository userAccountRepository;
    @Mock
    private EmployeeRepository employeeRepository;
    @Mock
    private PasswordEncoder passwordEncoder;

    private UserAccountServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new UserAccountServiceImpl(userAccountRepository, employeeRepository, passwordEncoder, CLOCK);
        when(passwordEncoder.encode(any())).thenAnswer(call -> "hashed:" + call.getArgument(0));
        when(userAccountRepository.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));
    }

    // --- helpers --------------------------------------------------------------------------------

    private static Employee employee(long id, boolean active) {
        Employee employee = new Employee(new Role("CASHIER", "អ្នកគិតលុយ"), "ស្រីនាង", Gender.FEMALE);
        ReflectionTestUtils.setField(employee, "id", id);
        employee.setActive(active);
        return employee;
    }

    private static UserAccount account(Employee employee) {
        UserAccount account = new UserAccount(employee, "sreyneang", "old-hash", NOW.minusDays(30));
        ReflectionTestUtils.setField(account, "id", 7L);
        return account;
    }

    /** Built with setters, the way Jackson fills it from JSON. */
    private static CreateUserAccountRequest createRequest(String username, String password) {
        CreateUserAccountRequest request = new CreateUserAccountRequest();
        request.setUsername(username);
        request.setPassword(password);
        return request;
    }

    private static ResetPasswordRequest resetRequest(String newPassword) {
        ResetPasswordRequest request = new ResetPasswordRequest();
        request.setNewPassword(newPassword);
        return request;
    }

    private static AccountStatusRequest status(boolean enabled) {
        AccountStatusRequest request = new AccountStatusRequest();
        request.setEnabled(enabled);
        return request;
    }

    // --- get ------------------------------------------------------------------------------------

    @Test
    void findByEmployeeId_showsLockedWhileTheLockRuns() {
        UserAccount account = account(employee(1092L, true));
        account.setLockedUntil(NOW.plusMinutes(5));
        account.setFailedLoginAttempts(5);
        when(userAccountRepository.findByEmployeeId(1092L)).thenReturn(Optional.of(account));

        UserAccountResponse response = service.findByEmployeeId(1092L);

        assertThat(response.getEmployeeId()).isEqualTo(1092L);
        assertThat(response.getUsername()).isEqualTo("sreyneang");
        assertThat(response.isLocked()).isTrue();
        assertThat(response.getLockedUntil()).isEqualTo(Instant.parse("2026-12-23T03:15:00Z"));
    }

    @Test
    void findByEmployeeId_aLockThatEndedIsNotLocked() {
        UserAccount account = account(employee(1092L, true));
        account.setLockedUntil(NOW.minusMinutes(1));
        when(userAccountRepository.findByEmployeeId(1092L)).thenReturn(Optional.of(account));

        assertThat(service.findByEmployeeId(1092L).isLocked()).isFalse();
    }

    @Test
    void findByEmployeeId_noLogin_throwsNotFound() {
        when(userAccountRepository.findByEmployeeId(1092L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findByEmployeeId(1092L)).isInstanceOf(ResourceNotFoundException.class);
    }

    // --- create ---------------------------------------------------------------------------------

    @Test
    void create_savesTheHashAndALowerCaseUsername() {
        when(employeeRepository.findById(1092L)).thenReturn(Optional.of(employee(1092L, true)));

        UserAccountResponse created = service.create(1092L, createRequest("SreyNeang", TEST_PASSWORD));

        ArgumentCaptor<UserAccount> saved = ArgumentCaptor.forClass(UserAccount.class);
        verify(userAccountRepository).saveAndFlush(saved.capture());
        assertThat(saved.getValue().getUsername()).isEqualTo("sreyneang");
        assertThat(saved.getValue().getPasswordHash()).isEqualTo("hashed:" + TEST_PASSWORD);
        assertThat(saved.getValue().getPasswordChangedAt()).isEqualTo(NOW);
        assertThat(created.isEnabled()).isTrue();
        assertThat(created.isLocked()).isFalse();
    }

    @Test
    void create_unknownEmployee_throwsNotFound() {
        when(employeeRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(9L, createRequest("sreyneang", TEST_PASSWORD)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void create_inactiveEmployee_is409WithoutAField() {
        when(employeeRepository.findById(1092L)).thenReturn(Optional.of(employee(1092L, false)));

        assertThatThrownBy(() -> service.create(1092L, createRequest("sreyneang", TEST_PASSWORD)))
                .isInstanceOfSatisfying(ConflictException.class, ex -> {
                    assertThat(ex.getCode()).isEqualTo(ErrorCode.EMPLOYEE_INACTIVE);
                    assertThat(ex.getFieldErrors()).isEmpty();
                });
        verify(userAccountRepository, never()).saveAndFlush(any());
    }

    @Test
    void create_employeeAlreadyHasALogin_is409() {
        when(employeeRepository.findById(1092L)).thenReturn(Optional.of(employee(1092L, true)));
        when(userAccountRepository.existsByEmployeeId(1092L)).thenReturn(true);

        assertThatThrownBy(() -> service.create(1092L, createRequest("sreyneang", TEST_PASSWORD)))
                .isInstanceOfSatisfying(ConflictException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo(ErrorCode.USER_ACCOUNT_EXISTS));
    }

    @Test
    void create_usernameTaken_is409OnUsername() {
        when(employeeRepository.findById(1092L)).thenReturn(Optional.of(employee(1092L, true)));
        when(userAccountRepository.existsByUsernameIgnoringCase("sreyneang")).thenReturn(true);

        assertThatThrownBy(() -> service.create(1092L, createRequest("sreyneang", TEST_PASSWORD)))
                .isInstanceOfSatisfying(ConflictException.class, ex -> {
                    assertThat(ex.getCode()).isEqualTo(ErrorCode.USERNAME_TAKEN);
                    assertThat(ex.getFieldErrors().get(0).getField()).isEqualTo("username");
                });
    }

    @Test
    void create_passwordSameAsUsernameIgnoringCase_is400OnPassword() {
        when(employeeRepository.findById(1092L)).thenReturn(Optional.of(employee(1092L, true)));

        assertThatThrownBy(() -> service.create(1092L, createRequest("sreyneang", "SreyNeang")))
                .isInstanceOfSatisfying(ValidationFailedException.class, ex -> {
                    assertThat(ex.getFieldErrors().get(0).getField()).isEqualTo("password");
                    assertThat(ex.getFieldErrors().get(0).getMessage())
                            .isEqualTo(UserAccountConstant.PASSWORD_SAME_AS_USERNAME);
                });
    }

    @Test
    void create_passwordOver72Bytes_is400() {
        when(employeeRepository.findById(1092L)).thenReturn(Optional.of(employee(1092L, true)));
        String khmer25 = "ក".repeat(25); // 25 characters but 75 bytes in UTF-8

        assertThatThrownBy(() -> service.create(1092L, createRequest("sreyneang", khmer25)))
                .isInstanceOfSatisfying(ValidationFailedException.class, ex -> assertThat(ex.getFieldErrors().get(0).getMessage())
                        .isEqualTo(UserAccountConstant.PASSWORD_TOO_LONG));
    }

    // --- reset password -------------------------------------------------------------------------

    @Test
    void resetPassword_savesTheNewHashAndClearsTheLock() {
        UserAccount account = account(employee(1092L, true));
        account.setFailedLoginAttempts(5);
        account.setLockedUntil(NOW.plusMinutes(10));
        when(userAccountRepository.findByEmployeeId(1092L)).thenReturn(Optional.of(account));

        service.resetPassword(1092L, resetRequest(TEST_PASSWORD));

        assertThat(account.getPasswordHash()).isEqualTo("hashed:" + TEST_PASSWORD);
        assertThat(account.getPasswordChangedAt()).isEqualTo(NOW);
        assertThat(account.getFailedLoginAttempts()).isZero();
        assertThat(account.getLockedUntil()).isNull();
        verify(userAccountRepository).saveAndFlush(account);
    }

    @Test
    void resetPassword_sameAsUsername_is400OnNewPassword() {
        when(userAccountRepository.findByEmployeeId(1092L)).thenReturn(Optional.of(account(employee(1092L, true))));

        assertThatThrownBy(() -> service.resetPassword(1092L, resetRequest("SREYNEANG")))
                .isInstanceOfSatisfying(ValidationFailedException.class,
                        ex -> assertThat(ex.getFieldErrors().get(0).getField()).isEqualTo("newPassword"));
        verify(userAccountRepository, never()).saveAndFlush(any());
    }

    @Test
    void resetPassword_noLogin_throwsNotFound() {
        when(userAccountRepository.findByEmployeeId(1092L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.resetPassword(1092L, resetRequest(TEST_PASSWORD)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // --- status ---------------------------------------------------------------------------------

    @Test
    void changeStatus_disablesTheLogin() {
        UserAccount account = account(employee(1092L, true));
        when(userAccountRepository.findByEmployeeId(1092L)).thenReturn(Optional.of(account));

        UserAccountResponse changed = service.changeStatus(1092L, status(false));

        assertThat(changed.isEnabled()).isFalse();
        assertThat(account.isEnabled()).isFalse();
    }
}
