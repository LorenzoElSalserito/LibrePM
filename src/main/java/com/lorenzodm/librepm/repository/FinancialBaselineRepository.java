package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.FinancialBaseline;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;


@Repository
public interface FinancialBaselineRepository extends JpaRepository<FinancialBaseline, String> {
    java.util.List<FinancialBaseline> findByBudgetId(String budgetId);
}
