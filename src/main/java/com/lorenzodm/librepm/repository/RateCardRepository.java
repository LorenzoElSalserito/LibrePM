package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.RateCard;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RateCardRepository extends JpaRepository<RateCard, String> {

    /** The rates of a project, newest period first. */
    List<RateCard> findByProjectIdOrderByEffectiveFromDesc(String projectId);
}
