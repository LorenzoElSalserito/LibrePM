package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.InstalledPlugin;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InstalledPluginRepository extends JpaRepository<InstalledPlugin, String> {
    List<InstalledPlugin> findAllByOrderByNameAsc();
}
