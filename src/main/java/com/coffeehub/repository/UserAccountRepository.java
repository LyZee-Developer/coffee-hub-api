package com.coffeehub.repository;

import com.coffeehub.model.UserAccount;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {

    /** Sign-in lookup (db-design 5.1): lower() on both sides to hit uk_employees_email_lower. */
    @Query("""
            select ua from UserAccount ua
            join fetch ua.employee e
            join fetch e.business
            where lower(e.email) = lower(:email)
            """)
    Optional<UserAccount> findForLogin(@Param("email") String email);

    /** Per-request session check, by primary key, with everything the principal needs. */
    @Query("""
            select ua from UserAccount ua
            join fetch ua.employee e
            join fetch e.business
            where ua.id = :id
            """)
    Optional<UserAccount> findForSession(@Param("id") Long id);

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
    int incrementFailedAttempts(@Param("id") Long id, @Param("now") Instant now);

    @Query("select ua.failedLoginAttempts from UserAccount ua where ua.id = :id")
    int findFailedAttempts(@Param("id") Long id);

    /** Locks the account and restarts the counter. */
    @Modifying
    @Query("""
            update UserAccount ua
            set ua.failedLoginAttempts = 0, ua.lockedUntil = :lockedUntil, ua.updatedAt = :now
            where ua.id = :id
            """)
    int lock(@Param("id") Long id, @Param("lockedUntil") Instant lockedUntil, @Param("now") Instant now);

    @Modifying
    @Query("""
            update UserAccount ua
            set ua.failedLoginAttempts = 0, ua.lockedUntil = null, ua.lastLoginAt = :now, ua.updatedAt = :now
            where ua.id = :id
            """)
    int recordSuccessfulLogin(@Param("id") Long id, @Param("now") Instant now);

    @Query("select ua.lockedUntil from UserAccount ua where ua.id = :id")
    Instant findLockedUntil(@Param("id") Long id);

    /** The account of one employee (1:1). */
    @Query("select ua from UserAccount ua where ua.employee.id = :employeeId")
    Optional<UserAccount> findByEmployeeId(@Param("employeeId") Long employeeId);
}
