package com.coffeehub.service.impl.permission;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.coffeehub.constant.PermissionConstant;
import com.coffeehub.exception.ResourceNotFoundException;
import com.coffeehub.exception.ValidationFailedException;
import com.coffeehub.model.Permission;
import com.coffeehub.model.PermissionItem;
import com.coffeehub.repository.PermissionItemRepository;
import com.coffeehub.repository.PermissionRepository;
import com.coffeehub.vo.permission.PermissionItemsRequest;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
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
class PermissionItemServiceImplTest {

    @Mock
    private PermissionRepository permissionRepository;
    @Mock
    private PermissionItemRepository permissionItemRepository;

    @InjectMocks
    private PermissionItemServiceImpl service;

    private final Permission employee = new Permission("employee", null, "Employees");
    private final Permission view = new Permission("employee.view", null, "View employees");
    private final Permission create = new Permission("employee.create", null, "Create an employee");
    private final Map<String, Permission> stored =
            Map.of("employee", employee, "employee.view", view, "employee.create", create);

    @BeforeEach
    void setUp() {
        when(permissionRepository.findById(any()))
                .thenAnswer(call -> Optional.ofNullable(stored.get(call.<String>getArgument(0))));
        when(permissionRepository.findAllById(anyIterable())).thenAnswer(call -> {
            List<Permission> found = new ArrayList<>();
            call.<Iterable<String>>getArgument(0).forEach(code -> {
                if (stored.containsKey(code)) {
                    found.add(stored.get(code));
                }
            });
            return found;
        });
    }

    private static PermissionItemsRequest request(String... itemCodes) {
        PermissionItemsRequest request = new PermissionItemsRequest();
        request.setItemCodes(List.of(itemCodes));
        return request;
    }

    private void assertRefused(String message, String... itemCodes) {
        assertThatThrownBy(() -> service.replace("employee", request(itemCodes)))
                .isInstanceOfSatisfying(ValidationFailedException.class, ex -> {
                    assertThat(ex.getFieldErrors().get(0).getField()).isEqualTo("itemCodes");
                    assertThat(ex.getFieldErrors().get(0).getMessage()).isEqualTo(message);
                });
        verify(permissionItemRepository, never()).saveAllAndFlush(any());
    }

    @Test
    void find_ignoresCaseAndUnknownIsNotFound() {
        when(permissionItemRepository.findActiveItemCodesOf("employee")).thenReturn(List.of("employee.view"));

        assertThat(service.findByPermissionCode("EMPLOYEE").getItemCodes()).containsExactly("employee.view");
        assertThatThrownBy(() -> service.findByPermissionCode("nope")).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void replace_takesOutReusesAndAddsWithoutDeleting() {
        PermissionItem viewRow = new PermissionItem(employee, view);
        when(permissionItemRepository.findByPermissionCode("employee")).thenReturn(List.of(viewRow));

        service.replace("employee", request("EMPLOYEE.CREATE"));

        assertThat(viewRow.isActive()).isFalse();
        verify(permissionItemRepository).saveAllAndFlush(argThat(rows -> {
            List<PermissionItem> saved = new ArrayList<>();
            rows.forEach(saved::add);
            return saved.size() == 2 && saved.get(1).getItem() == create && saved.get(1).isActive();
        }));

        service.replace("employee", request("employee.view"));
        assertThat(viewRow.isActive()).isTrue();
    }

    @Test
    void replace_leavesRowsOfASwitchedOffItemAlone() {
        PermissionItem viewRow = new PermissionItem(employee, view);
        view.setActive(false);
        when(permissionItemRepository.findByPermissionCode("employee")).thenReturn(List.of(viewRow));

        service.replace("employee", request());

        assertThat(viewRow.isActive()).isTrue();
    }

    @Test
    void replace_itself_is400() {
        assertRefused(PermissionConstant.ITEM_IS_ITSELF, "employee.view", "EMPLOYEE");
    }

    @Test
    void replace_itemThatAlreadyContainsThePermission_is400() {
        // employee.create > employee.view > employee, so employee cannot contain employee.create.
        PermissionItem createHasView = new PermissionItem(create, view);
        PermissionItem viewHasEmployee = new PermissionItem(view, employee);
        when(permissionItemRepository.findByActiveTrue()).thenReturn(List.of(createHasView, viewHasEmployee));

        assertRefused(PermissionConstant.ITEM_MAKES_CIRCLE, "employee.view");
        assertRefused(PermissionConstant.ITEM_MAKES_CIRCLE, "employee.create");
    }

    @Test
    void replace_sameCodeTwice_is400() {
        assertRefused(PermissionConstant.PERMISSION_CODES_DUPLICATE, "employee.view", "EMPLOYEE.VIEW");
    }

    @Test
    void replace_unknownOrInactive_is400() {
        create.setActive(false);
        assertRefused(PermissionConstant.PERMISSION_CODES_INVALID, "nope");
        assertRefused(PermissionConstant.PERMISSION_CODES_INVALID, "employee.create");
    }
}
