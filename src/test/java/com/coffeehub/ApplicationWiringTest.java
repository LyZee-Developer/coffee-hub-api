package com.coffeehub;

import static org.assertj.core.api.Assertions.assertThat;

import com.coffeehub.repository.BranchRepository;
import com.coffeehub.repository.BusinessSettingsRepository;
import com.coffeehub.repository.EmployeeBranchRepository;
import com.coffeehub.repository.EmployeeRepository;
import com.coffeehub.repository.InvitationRepository;
import com.coffeehub.repository.PermissionRepository;
import com.coffeehub.repository.RolePermissionRepository;
import com.coffeehub.repository.RoleRepository;
import com.coffeehub.repository.UserAccountRepository;
import com.coffeehub.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Boots the whole application without a database: Hibernate builds its metamodel and Spring Data parses every
 * {@code @Query} (so a bad JPQL string or entity mapping fails here), Flyway is off and no connection is opened.
 * It does not prove the mapping matches the real schema; that needs PostgreSQL ({@code ddl-auto=validate}).
 */
@SpringBootTest(properties = {
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=none",
        "spring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect",
        "spring.jpa.properties.hibernate.boot.allow_jdbc_metadata_access=false",
        "spring.datasource.url=jdbc:postgresql://localhost:1/unused",
        "spring.datasource.hikari.initialization-fail-timeout=-1"
})
class ApplicationWiringTest {

    @Autowired
    private AuthService authService;
    @Autowired
    private UserAccountRepository userAccountRepository;
    @Autowired
    private BranchRepository branchRepository;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private EmployeeRepository employeeRepository;
    @Autowired
    private EmployeeBranchRepository employeeBranchRepository;
    @Autowired
    private BusinessSettingsRepository businessSettingsRepository;
    @Autowired
    private PermissionRepository permissionRepository;
    @Autowired
    private RolePermissionRepository rolePermissionRepository;
    @Autowired
    private InvitationRepository invitationRepository;
    @Autowired
    private SecurityFilterChain securityFilterChain;

    @Test
    void contextStartsWithAllQueriesAndMappingsParsed() {
        assertThat(authService).isNotNull();
        assertThat(userAccountRepository).isNotNull();
        assertThat(branchRepository).isNotNull();
        assertThat(roleRepository).isNotNull();
        assertThat(employeeRepository).isNotNull();
        assertThat(employeeBranchRepository).isNotNull();
        assertThat(businessSettingsRepository).isNotNull();
        assertThat(permissionRepository).isNotNull();
        assertThat(rolePermissionRepository).isNotNull();
        assertThat(invitationRepository).isNotNull();
        assertThat(securityFilterChain).isNotNull();
    }
}
