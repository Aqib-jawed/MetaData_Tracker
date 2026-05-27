package com.metatracker.repository;

import com.metatracker.entity.DiffCache;
import com.metatracker.entity.MetadataObject;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DiffCacheRepository extends JpaRepository<DiffCache, UUID> {

    /**
     * Finds a cached diff for the exact object and version pair.
     *
     * @param metadataObject tracked object
     * @param versionFrom source version
     * @param versionTo target version
     * @return optional cached diff
     */
    Optional<DiffCache> findByMetadataObjectAndVersionFromAndVersionTo(
            MetadataObject metadataObject,
            Integer versionFrom,
            Integer versionTo
    );
}
