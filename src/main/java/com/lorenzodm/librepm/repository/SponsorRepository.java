package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.Sponsor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SponsorRepository extends JpaRepository<Sponsor, String> {

    /** Registered by the project, or linked to it by one of its sponsor commitments. */
    @Query("select e from Sponsor e where e.projectId = :projectId"
            + " or e.id in (select c.sponsorId from SponsorCommitment c where c.projectId = :projectId) order by e.name")
    List<Sponsor> findVisibleInProject(@Param("projectId") String projectId);

    List<Sponsor> findByProjectId(String projectId);
}
