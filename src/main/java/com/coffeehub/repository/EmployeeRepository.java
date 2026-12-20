package com.coffeehub.repository;

import com.coffeehub.dto.EmployeeRef;
import com.coffeehub.model.Employee;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EmployeeRepository extends JpaRepository<Employee, Long>, EmployeeSearchRepository {

    @Query("select count(e) > 0 from Employee e where lower(e.email) = lower(:email)")
    boolean existsByEmailIgnoringCase(@Param("email") String email);

    @Query("select count(e) > 0 from Employee e where lower(e.email) = lower(:email) and e.id <> :id")
    boolean existsByEmailIgnoringCaseAndIdNot(@Param("email") String email, @Param("id") Long id);

    @Query("select e from Employee e where e.id = :id and e.business.id = :businessId")
    Optional<Employee> findByIdAndBusinessId(@Param("id") Long id, @Param("businessId") Long businessId);

    /** Names for createdBy / updatedBy in one query (no N+1). Limited to the business as a second safeguard. */
    @Query("select new com.coffeehub.dto.EmployeeRef(e.id, e.fullName) from Employee e"
            + " where e.business.id = :businessId and e.id in :ids")
    List<EmployeeRef> findRefsByBusinessAndIdIn(@Param("businessId") Long businessId,
            @Param("ids") Collection<Long> ids);
}
