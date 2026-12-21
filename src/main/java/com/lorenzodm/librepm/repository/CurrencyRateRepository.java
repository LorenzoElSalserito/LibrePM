package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.CurrencyRate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;


@Repository
public interface CurrencyRateRepository extends JpaRepository<CurrencyRate, String> {
}
