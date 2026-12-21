package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.BudgetLine;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BudgetLineRepository extends JpaRepository<BudgetLine, String> {
    List<BudgetLine> findByBudgetIdOrderBySortOrderAsc(String budgetId);

    /** Adds {@code delta} to the line's actual amount in one statement, so concurrent cost records never lose an update. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update BudgetLine l set l.actualAmount = l.actualAmount + :delta where l.id = :id")
    int addActual(@Param("id") String id, @Param("delta") double delta);
}
