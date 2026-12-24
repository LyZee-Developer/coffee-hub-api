package com.coffeehub.service.impl.permission;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.coffeehub.constant.ErrorCode;
import com.coffeehub.dto.PermissionResponse;
import com.coffeehub.exception.ConflictException;
import com.coffeehub.exception.ResourceNotFoundException;
import com.coffeehub.model.Permission;
import com.coffeehub.repository.PermissionRepository;
import com.coffeehub.vo.common.StatusRequest;
import com.coffeehub.vo.permission.CreatePermissionRequest;
import com.coffeehub.vo.permission.UpdatePermissionRequest;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PermissionServiceImplTest {

    @Mock
    private PermissionRepository permissionRepository;

    @InjectMocks
    private PermissionServiceImpl service;

    @BeforeEach
    void setUp() {
        stored("employee.view");
        when(permissionRepository.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));
    }

    private void stored(String code) {
        Permission permission = new Permission(code, "About " + code);
        when(permissionRepository.findById(code)).thenReturn(Optional.of(permission));
        when(permissionRepository.existsById(code)).thenReturn(true);
    }

    private static CreatePermissionRequest createRequest(String code) {
        CreatePermissionRequest request = new CreatePermissionRequest();
        request.setCode(code);
        request.setDescription("View employees");
        return request;
    }

    private static UpdatePermissionRequest updateRequest() {
        UpdatePermissionRequest request = new UpdatePermissionRequest();
        request.setDescription("New text");
        return request;
    }

    private static StatusRequest status(boolean active) {
        StatusRequest request = new StatusRequest();
        request.setActive(active);
        return request;
    }

    @Test
    void findByCode_ignoresCaseAndUnknownIsNotFound() {
        assertThat(service.findByCode("Employee.View").getCode()).isEqualTo("employee.view");
        assertThatThrownBy(() -> service.findByCode("nope")).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void create_savesTheCodeInLowerCaseAndIsActive() {
        PermissionResponse created = service.create(createRequest("Employee.Create"));

        assertThat(created.getCode()).isEqualTo("employee.create");
        assertThat(created.isActive()).isTrue();
    }

    @Test
    void create_codeTakenIgnoringCase_is409() {
        assertThatThrownBy(() -> service.create(createRequest("EMPLOYEE.VIEW")))
                .isInstanceOfSatisfying(ConflictException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo(ErrorCode.PERMISSION_CODE_TAKEN));
        verify(permissionRepository, never()).saveAndFlush(any());
    }

    @Test
    void update_changesTheDescription() {
        assertThat(service.update("employee.view", updateRequest()).getDescription()).isEqualTo("New text");
    }

    @Test
    void changeStatus_offAndOnAgain() {
        assertThat(service.changeStatus("employee.view", status(false)).isActive()).isFalse();
        assertThat(service.changeStatus("employee.view", status(true)).isActive()).isTrue();
    }
}
