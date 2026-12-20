package com.coffeehub.repository;

import com.coffeehub.model.EmployeeBranch;
import com.coffeehub.model.EmployeeBranchId;
import com.coffeehub.view.EmployeeBranchRow;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EmployeeBranchRepository extends JpaRepository<EmployeeBranch, EmployeeBranchId> {

    /** Branches of the employees on one page, inactive ones included (db-design 4.4). One query, any page size. */
    @Query("""
            select new com.coffeehub.view.EmployeeBranchRow(es.id.employeeId, s.id, s.code, s.name)
            from EmployeeBranch es, Branch s
            where es.id.employeeId in :employeeIds
              and s.id = es.id.branchId
              and s.business.id = es.businessId
            order by es.id.employeeId, lower(s.name), s.id
            """)
    List<EmployeeBranchRow> findBranchRows(@Param("employeeIds") Collection<Long> employeeIds);

    @Query("select es.id.branchId from EmployeeBranch es where es.id.employeeId = :employeeId")
    List<Long> findBranchIds(@Param("employeeId") Long employeeId);

    /** Executes at once (before the inserts of the same save), so it never collides with them on the primary key. */
    @Modifying(flushAutomatically = true)
    @Query("delete from EmployeeBranch es where es.id.employeeId = :employeeId and es.id.branchId in :branchIds")
    int deleteByEmployeeIdAndBranchIdIn(@Param("employeeId") Long employeeId,
            @Param("branchIds") Collection<Long> branchIds);
}
