package com.metatracker.repository;

import com.metatracker.entity.MetadataObject;
import com.metatracker.entity.MetadataVersion;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MetadataVersionRepository extends JpaRepository<MetadataVersion, UUID> {

    /**
     * Finds the latest version for a metadata object.
     *
     * @param metadataObject tracked object
     * @return optional latest version
     */
    Optional<MetadataVersion> findTopByMetadataObjectOrderByVersionNumberDesc(MetadataObject metadataObject);

    /**
     * Finds a specific version number for a metadata object.
     *
     * @param metadataObject tracked object
     * @param versionNumber version number
     * @return optional version
     */
    Optional<MetadataVersion> findByMetadataObjectAndVersionNumber(MetadataObject metadataObject, Integer versionNumber);

    /**
     * Lists all versions for an object from newest to oldest.
     *
     * @param metadataObject tracked object
     * @param pageable page request
     * @return version page
     */
    Page<MetadataVersion> findByMetadataObjectOrderByVersionNumberDesc(MetadataObject metadataObject, Pageable pageable);

    /**
     * Returns the current highest version number for an object.
     *
     * @param metadataObject tracked object
     * @return highest version number or null
     */
    @Query("select max(v.versionNumber) from MetadataVersion v where v.metadataObject = :metadataObject")
    Integer findMaxVersionNumber(@Param("metadataObject") MetadataObject metadataObject);
}
