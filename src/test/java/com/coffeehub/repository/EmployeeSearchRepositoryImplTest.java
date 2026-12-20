package com.coffeehub.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.coffeehub.enumeration.EmployeeRole;
import com.coffeehub.enumeration.EmployeeStatus;
import com.coffeehub.specification.filter.EmployeeRequestFilter;
import org.junit.jupiter.api.Test;

class EmployeeSearchRepositoryImplTest {

    private static EmployeeRequestFilter filter(String sort, String search, EmployeeRole role, Long branchId,
            EmployeeStatus status) {
        return new EmployeeRequestFilter(null, null, sort, search, role, branchId, status);
    }

    @Test
    void defaultSortIsCaseInsensitiveNameAscendingWithIdAsTieBreak() {
        String hql = EmployeeSearchRepositoryImpl.pageHql(filter(null, null, null, null, null));

        assertThat(hql).endsWith("order by lower(e.fullName) asc, e.id asc");
        assertThat(hql).contains("left join UserAccount ua on ua.employee = e")
                .contains("where e.business.id = :businessId")
                .doesNotContain(":pattern", ":role", ":active", ":branchId");
    }

    @Test
    void everyWhitelistedSortHasItsOrderByAndDirection() {
        assertThat(EmployeeSearchRepositoryImpl.pageHql(filter("email,desc", null, null, null, null)))
                .endsWith("order by lower(e.email) desc, e.id asc");
        assertThat(EmployeeSearchRepositoryImpl.pageHql(filter("createdAt,desc", null, null, null, null)))
                .endsWith("order by e.createdAt desc, e.id asc");
        String role = EmployeeSearchRepositoryImpl.pageHql(filter("role,asc", null, null, null, null));
        assertThat(role).contains("when com.coffeehub.enumeration.EmployeeRole.OWNER then 0")
                .contains("when com.coffeehub.enumeration.EmployeeRole.MANAGER then 1 else 2 end asc, e.id asc");
    }

    @Test
    void filtersAreAddedOnlyWhenPresentAndTheBranchFilterIsAnExistsSubquery() {
        String hql = EmployeeSearchRepositoryImpl.pageHql(
                filter(null, "ann", EmployeeRole.MANAGER, 7L, EmployeeStatus.ACTIVE));

        assertThat(hql).contains("lower(e.fullName) like :pattern escape '!'")
                .contains("lower(e.email) like :pattern escape '!'")
                .contains("e.role = :role").contains("e.active = :active")
                .contains("exists (select 1 from EmployeeBranch es where es.id.employeeId = e.id and es.id.branchId = :branchId)");
        String count = EmployeeSearchRepositoryImpl.countHql(
                filter(null, "ann", EmployeeRole.MANAGER, 7L, EmployeeStatus.ACTIVE));
        assertThat(count).startsWith("select count(e) from Employee e where e.business.id = :businessId")
                .doesNotContain("UserAccount").doesNotContain("order by");
    }

    @Test
    void theRawSortTextNeverReachesTheQuery() {
        // an invalid value would be rejected by validation; even if one got through, the switch is closed
        assertThat(EmployeeSearchRepositoryImpl.pageHql(filter("fullName,desc", null, null, null, null)))
                .doesNotContain("fullName,desc");
    }

    @Test
    void theFilterAppliesDefaultsAndTrimsTheSearch() {
        EmployeeRequestFilter f = new EmployeeRequestFilter(null, null, " ", "  x ", null, null, null);

        assertThat(f.page()).isZero();
        assertThat(f.size()).isEqualTo(20);
        assertThat(f.sort()).isEqualTo("fullName,asc");
        assertThat(f.search()).isEqualTo("x");
        assertThat(new EmployeeRequestFilter(null, null, null, "   ", null, null, null).search()).isNull();
        assertThat(new EmployeeRequestFilter(null, null, "role", null, null, null, null).descending()).isFalse();
    }
}
