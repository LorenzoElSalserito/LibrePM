package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.BaselineTaskSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;


@Repository
public interface BaselineTaskSnapshotRepository extends JpaRepository<BaselineTaskSnapshot, String> {
}
