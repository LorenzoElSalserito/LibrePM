package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RoleRepository extends JpaRepository<Role, String> {

    boolean existsByNameIgnoreCase(String name);

    /** Roles that can be given to a member: neither deleted nor retired. */
    @Query("SELECT r FROM Role r WHERE r.deletedAt IS NULL AND r.retired = false ORDER BY r.name ASC")
    List<Role> findAllActive();
}
