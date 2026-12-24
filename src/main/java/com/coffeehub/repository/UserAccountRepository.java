package com.coffeehub.repository;

import com.coffeehub.model.UserAccount;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {

    @Query("""
            select ua from UserAccount ua
            join fetch ua.employee e
            left join fetch e.role
            where lower(ua.username) = lower(:username)
            """)
    Optional<UserAccount> findForLogin(@Param("username") String username);

    @Query("select count(ua) > 0 from UserAccount ua where lower(ua.username) = lower(:username)")
    boolean existsByUsernameIgnoringCase(@Param("username") String username);

    @Modifying
    @Query("""
            update UserAccount ua
            set ua.failedLoginAttempts = ua.failedLoginAttempts + 1, ua.updatedAt = :now
            where ua.id = :id and (ua.lockedUntil is null or ua.lockedUntil <= :now)
            """)
    int incrementFailedAttempts(@Param("id") Long id, @Param("now") LocalDateTime now);

    @Query("select ua.failedLoginAttempts from UserAccount ua where ua.id = :id")
    int findFailedAttempts(@Param("id") Long id);

    /** Locks the account and restarts the counter. */
    @Modifying
    @Query("""
            update UserAccount ua
            set ua.failedLoginAttempts = 0, ua.lockedUntil = :lockedUntil, ua.updatedAt = :now
            where ua.id = :id
            """)
    int lock(@Param("id") Long id, @Param("lockedUntil") LocalDateTime lockedUntil, @Param("now") LocalDateTime now);

    @Modifying
    @Query("""
            update UserAccount ua
            set ua.failedLoginAttempts = 0, ua.lockedUntil = null, ua.lastLoginAt = :now, ua.updatedAt = :now
            where ua.id = :id
            """)
    int recordSuccessfulLogin(@Param("id") Long id, @Param("now") LocalDateTime now);

    @Query("select ua.lockedUntil from UserAccount ua where ua.id = :id")
    LocalDateTime findLockedUntil(@Param("id") Long id);

    /** One row of {@link #findUsernamesOf}. */
    interface EmployeeUsername {
        Long getEmployeeId();

        String getUsername();
    }

    /** The login name of each of these employees that has a login: one query for a whole page. */
    @Query("select ua.employee.id as employeeId, ua.username as username from UserAccount ua where ua.employee.id in :employeeIds")
    List<EmployeeUsername> findUsernamesOf(@Param("employeeIds") Collection<Long> employeeIds);

    /** The login of one employee (at most one, uk_user_accounts_employee). */
    Optional<UserAccount> findByEmployeeId(Long employeeId);

    boolean existsByEmployeeId(Long employeeId);

    /** One login with its employee and role in the same query. */
    @EntityGraph(attributePaths = {"employee", "employee.role"})
    Optional<UserAccount> findWithEmployeeById(Long id);

    /** Enabled logins of active employees, without those whose role is in the list. */
    @Query("""
            select ua from UserAccount ua
            join fetch ua.employee e
            left join fetch e.role r
            where ua.enabled = true
              and e.active = true
              and (r is null or r.code not in :excludedRoleCodes)
            order by ua.username
            """)
    List<UserAccount> findOptions(@Param("excludedRoleCodes") Collection<String> excludedRoleCodes);
}
