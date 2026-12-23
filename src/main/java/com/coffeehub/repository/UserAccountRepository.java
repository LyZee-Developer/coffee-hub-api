package com.coffeehub.repository;

import com.coffeehub.model.UserAccount;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {

    /** Sign-in lookup: lower() on both sides so it uses uk_user_accounts_username_lower (case-insensitive login). */
    @Query("""
            select ua from UserAccount ua
            join fetch ua.employee e
            join fetch e.role
            where lower(ua.username) = lower(:username)
            """)
    Optional<UserAccount> findForLogin(@Param("username") String username);

    @Query("select count(ua) > 0 from UserAccount ua where lower(ua.username) = lower(:username)")
    boolean existsByUsernameIgnoringCase(@Param("username") String username);

    /**
     * Counts one wrong password, unless the account is locked right now (attempts during a lock neither count
     * nor extend it). Atomic in the database; bulk updates bypass JPA auditing, so updated_at is set here.
     */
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
}
