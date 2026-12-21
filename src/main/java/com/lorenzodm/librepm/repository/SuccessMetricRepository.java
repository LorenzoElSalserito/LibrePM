package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.SuccessMetric;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;


@Repository
public interface SuccessMetricRepository extends JpaRepository<SuccessMetric, String> {
}
