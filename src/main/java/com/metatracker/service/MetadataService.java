package com.metatracker.service;

import com.metatracker.dto.metadata.CreateMetadataRequest;
import com.metatracker.dto.metadata.MetadataHistoryResponse;
import com.metatracker.dto.metadata.MetadataObjectResponse;
import com.metatracker.dto.metadata.MetadataObjectSummaryResponse;
import com.metatracker.dto.metadata.MetadataVersionResponse;
import com.metatracker.dto.metadata.UpdateMetadataRequest;
import com.metatracker.entity.MetadataObject;
import com.metatracker.entity.MetadataVersion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface MetadataService {

    /**
     * Creates a metadata object and its initial version.
     *
     * @param request create request
     * @return created metadata response
     */
    MetadataObjectResponse create(CreateMetadataRequest request);

    /**
     * Lists active metadata objects with optional filters.
     *
     * @param namespace optional namespace
     * @param type optional type
     * @param pageable page request
     * @return page of summaries
     */
    Page<MetadataObjectSummaryResponse> list(String namespace, String type, Pageable pageable);

    /**
     * Returns the latest metadata object state.
     *
     * @param namespace object namespace
     * @param type object type
     * @param name object name
     * @return latest metadata response
     */
    MetadataObjectResponse getLatest(String namespace, String type, String name);

    /**
     * Saves a new version for an existing metadata object.
     *
     * @param namespace object namespace
     * @param type object type
     * @param name object name
     * @param request update request
     * @return latest metadata response
     */
    MetadataObjectResponse update(String namespace, String type, String name, UpdateMetadataRequest request);

    /**
     * Soft deletes a metadata object without deleting versions.
     *
     * @param namespace object namespace
     * @param type object type
     * @param name object name
     */
    void softDelete(String namespace, String type, String name);

    /**
     * Lists version history for an object.
     *
     * @param namespace object namespace
     * @param type object type
     * @param name object name
     * @param pageable page request
     * @return page of history rows
     */
    Page<MetadataHistoryResponse> history(String namespace, String type, String name, Pageable pageable);

    /**
     * Returns a specific version payload and metadata.
     *
     * @param namespace object namespace
     * @param type object type
     * @param name object name
     * @param versionNumber version number
     * @return version response
     */
    MetadataVersionResponse getVersion(String namespace, String type, String name, Integer versionNumber);

    /**
     * Finds an active object or throws when it is missing.
     *
     * @param namespace object namespace
     * @param type object type
     * @param name object name
     * @return metadata object
     */
    MetadataObject requireActiveObject(String namespace, String type, String name);

    /**
     * Finds a specific version or throws when it is missing.
     *
     * @param metadataObject metadata object
     * @param versionNumber version number
     * @return metadata version
     */
    MetadataVersion requireVersion(MetadataObject metadataObject, Integer versionNumber);

    /**
     * Creates a rollback version from an existing payload.
     *
     * @param metadataObject metadata object
     * @param targetVersion target version
     * @param reason rollback reason
     * @return newly created rollback version
     */
    MetadataVersion createRollbackVersion(MetadataObject metadataObject, MetadataVersion targetVersion, String reason);
}
