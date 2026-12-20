package com.coffeehub.repository;

import com.coffeehub.model.Business;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BusinessRepository extends JpaRepository<Business, Long> {

    /**
     * Locks the business row until the transaction ends. Used to serialize "deactivate a branch" calls, so two
     * owners cannot each deactivate a different branch and leave the business with none (contract 4.5).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Business b where b.id = :id")
    Optional<Business> findByIdForUpdate(@Param("id") Long id);
}
