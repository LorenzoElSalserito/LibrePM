package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.PersonalAccessToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PersonalAccessTokenRepository extends JpaRepository<PersonalAccessToken, String> {
    Optional<PersonalAccessToken> findByTokenHashAndRevokedAtIsNull(String tokenHash);
    List<PersonalAccessToken> findByUserIdAndRevokedAtIsNullOrderByCreatedAtDesc(String userId);
    long countByUserIdAndRevokedAtIsNull(String userId);
    void deleteByUserId(String userId);
}
