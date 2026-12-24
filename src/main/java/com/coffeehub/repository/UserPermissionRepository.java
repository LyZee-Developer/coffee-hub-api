package com.coffeehub.repository;

import com.coffeehub.model.UserPermission;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserPermissionRepository extends JpaRepository<UserPermission, Long> {

    /** Every link of one login, active or not (to change the set without deleting rows). */
    @EntityGraph(attributePaths = "permission")
    List<UserPermission> findByUserAccountId(Long userAccountId);

    /** The login's own permissions now: the link and the permission are both switched on. */
    @Query("""
            select p.code
            from UserPermission up join up.permission p
            where up.userAccount.id = :userAccountId
              and up.active = true
              and p.active = true
            order by p.code
            """)
    List<String> findActiveCodesOf(@Param("userAccountId") Long userAccountId);

    /** The same for every login at once, sorted by username, without logins whose role is in the list. */
    @Query("""
            select up
            from UserPermission up
            join fetch up.permission p
            join fetch up.userAccount ua
            join fetch ua.employee e
            left join fetch e.role r
            where up.active = true
              and p.active = true
              and (r is null or r.code not in :excludedRoleCodes)
            order by ua.username, p.code
            """)
    List<UserPermission> findAllActive(@Param("excludedRoleCodes") Collection<String> excludedRoleCodes);
}
