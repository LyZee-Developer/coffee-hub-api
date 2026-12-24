package com.coffeehub.service.impl.permission;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.coffeehub.constant.ErrorCode;
import com.coffeehub.constant.PermissionConstant;
import com.coffeehub.dto.PermissionResponse;
import com.coffeehub.exception.ConflictException;
import com.coffeehub.exception.ResourceNotFoundException;
import com.coffeehub.exception.ValidationFailedException;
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

    // employee > employee.manage > employee.create
    private Permission employee;
    private Permission manage;
    private Permission create;

    @BeforeEach
    void setUp() {
        employee = stored("employee", null);
        manage = stored("employee.manage", employee);
        create = stored("employee.create", manage);
        when(permissionRepository.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));
    }

    private Permission stored(String code, Permission parent) {
        Permission permission = new Permission(code, parent, "About " + code);
        when(permissionRepository.findById(code)).thenReturn(Optional.of(permission));
        when(permissionRepository.existsById(code)).thenReturn(true);
        return permission;
    }

    private static CreatePermissionRequest createRequest(String code, String parentCode) {
        CreatePermissionRequest request = new CreatePermissionRequest();
        request.setCode(code);
        request.setParentCode(parentCode);
        request.setDescription("View employees");
        return request;
    }

    private static UpdatePermissionRequest updateRequest(String parentCode) {
        UpdatePermissionRequest request = new UpdatePermissionRequest();
        request.setParentCode(parentCode);
        request.setDescription("New text");
        return request;
    }

    private static StatusRequest status(boolean active) {
        StatusRequest request = new StatusRequest();
        request.setActive(active);
        return request;
    }

    // --- read and create ------------------------------------------------------------------------

    @Test
    void findByCode_ignoresCaseAndUnknownIsNotFound() {
        assertThat(service.findByCode("EMPLOYEE.MANAGE").getParentCode()).isEqualTo("employee");
        assertThatThrownBy(() -> service.findByCode("NOPE")).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void create_savesLowerCaseCodesAndIsActive() {
        PermissionResponse created = service.create(createRequest("EMPLOYEE.VIEW", "EMPLOYEE"));

        assertThat(created.getCode()).isEqualTo("employee.view");
        assertThat(created.getParentCode()).isEqualTo("employee");
        assertThat(created.isActive()).isTrue();
    }

    @Test
    void create_withoutParent_isTopLevel() {
        assertThat(service.create(createRequest("branch", null)).getParentCode()).isNull();
    }

    @Test
    void create_codeTakenIgnoringCase_is409() {
        assertThatThrownBy(() -> service.create(createRequest("EMPLOYEE", null)))
                .isInstanceOfSatisfying(ConflictException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo(ErrorCode.PERMISSION_CODE_TAKEN));
        verify(permissionRepository, never()).saveAndFlush(any());
    }

    @Test
    void create_unknownOrInactiveParent_is400OnParentCode() {
        employee.setActive(false);
        for (String parentCode : new String[] {"NOPE", "employee", ""}) {
            assertThatThrownBy(() -> service.create(createRequest("employee.view", parentCode)))
                    .isInstanceOfSatisfying(ValidationFailedException.class, ex -> assertThat(ex.getFieldErrors().get(0).getField())
                            .isEqualTo("parentCode"));
        }
    }

    // --- update ---------------------------------------------------------------------------------

    @Test
    void update_changesParentAndDescription() {
        PermissionResponse updated = service.update("employee.create", updateRequest("employee"));

        assertThat(updated.getParentCode()).isEqualTo("employee");
        assertThat(updated.getDescription()).isEqualTo("New text");
    }

    @Test
    void update_nullParent_movesToTopLevel() {
        assertThat(service.update("employee.create", updateRequest(null)).getParentCode()).isNull();
    }

    @Test
    void update_underItselfOrAnyPermissionBelow_is400() {
        for (String parentCode : new String[] {"employee", "employee.manage", "employee.create"}) {
            assertThatThrownBy(() -> service.update("employee", updateRequest(parentCode)))
                    .isInstanceOfSatisfying(ValidationFailedException.class, ex -> assertThat(ex.getFieldErrors().get(0).getMessage())
                            .isEqualTo(PermissionConstant.PARENT_IS_ITSELF_OR_BELOW));
        }
        verify(permissionRepository, never()).saveAndFlush(any());
    }

    @Test
    void update_sameParentThatIsOff_stillAllowsANewDescription() {
        manage.setActive(false);
        create.setActive(false);

        assertThat(service.update("employee.create", updateRequest("employee.manage")).getDescription())
                .isEqualTo("New text");
    }

    // --- status ---------------------------------------------------------------------------------

    @Test
    void changeStatus_offWithActiveChildren_is409() {
        when(permissionRepository.existsByParentCodeAndActiveTrue("employee")).thenReturn(true);

        assertThatThrownBy(() -> service.changeStatus("employee", status(false)))
                .isInstanceOfSatisfying(ConflictException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo(ErrorCode.PERMISSION_HAS_ACTIVE_CHILDREN));
        assertThat(employee.isActive()).isTrue();
    }

    @Test
    void changeStatus_onWhileParentIsOff_is409() {
        manage.setActive(false);
        create.setActive(false);

        assertThatThrownBy(() -> service.changeStatus("employee.create", status(true)))
                .isInstanceOfSatisfying(ConflictException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo(ErrorCode.PERMISSION_PARENT_INACTIVE));
    }

    @Test
    void changeStatus_offAndOnAgain() {
        assertThat(service.changeStatus("employee.create", status(false)).isActive()).isFalse();
        assertThat(service.changeStatus("employee.create", status(true)).isActive()).isTrue();
    }
}
