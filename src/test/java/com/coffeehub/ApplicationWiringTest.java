package com.coffeehub;

import static org.assertj.core.api.Assertions.assertThat;

import com.coffeehub.repository.BranchRepository;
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
    private SecurityFilterChain securityFilterChain;

    @Autowired
    private jakarta.persistence.EntityManager entityManager;

    /** Hibernate parses and type-checks the hand-built list queries (every sort, every filter) without a database. */
    @Test
    void theEmployeeListQueriesAreValidHql() {
        for (String sort : new String[] {"fullName,asc", "email,desc", "role,asc", "role,desc", "createdAt,desc"}) {
            var filter = new com.coffeehub.specification.filter.EmployeeRequestFilter(1, 10, sort, "ann", 
                    com.coffeehub.enumeration.EmployeeRole.MANAGER, 7L, com.coffeehub.enumeration.EmployeeStatus.ACTIVE);
            entityManager.createQuery(com.coffeehub.repository.EmployeeSearchRepositoryImplAccess.pageHql(filter),
                    com.coffeehub.view.EmployeeRow.class);
            entityManager.createQuery(com.coffeehub.repository.EmployeeSearchRepositoryImplAccess.countHql(filter),
                    Long.class);
        }
        var none = new com.coffeehub.specification.filter.EmployeeRequestFilter(null, null, null, null, null, null, null);
        entityManager.createQuery(com.coffeehub.repository.EmployeeSearchRepositoryImplAccess.pageHql(none),
                com.coffeehub.view.EmployeeRow.class);
    }

    @Test
    void contextStartsWithAllQueriesAndMappingsParsed() {
        assertThat(authService).isNotNull();
        assertThat(userAccountRepository).isNotNull();
        assertThat(branchRepository).isNotNull();
        assertThat(securityFilterChain).isNotNull();
    }
}
