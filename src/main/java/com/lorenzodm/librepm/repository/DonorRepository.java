package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.Donor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DonorRepository extends JpaRepository<Donor, String> {

    /** Registered by the project, or linked to it by one of its donation records. */
    @Query("select e from Donor e where e.projectId = :projectId"
            + " or e.id in (select c.donorId from Donation c where c.projectId = :projectId) order by e.name")
    List<Donor> findVisibleInProject(@Param("projectId") String projectId);

    List<Donor> findByProjectId(String projectId);
}
