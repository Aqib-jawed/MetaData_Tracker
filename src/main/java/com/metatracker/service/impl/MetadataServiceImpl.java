package com.metatracker.service.impl;

import com.metatracker.dto.metadata.CreateMetadataRequest;
import com.metatracker.dto.metadata.MetadataHistoryResponse;
import com.metatracker.dto.metadata.MetadataObjectResponse;
import com.metatracker.dto.metadata.MetadataObjectSummaryResponse;
import com.metatracker.dto.metadata.MetadataVersionResponse;
import com.metatracker.dto.metadata.UpdateMetadataRequest;
import com.metatracker.entity.MetadataObject;
import com.metatracker.entity.MetadataVersion;
import com.metatracker.exception.ChecksumConflictException;
import com.metatracker.exception.InvalidVersionException;
import com.metatracker.exception.ResourceNotFoundException;
import com.metatracker.repository.MetadataObjectRepository;
import com.metatracker.repository.MetadataVersionRepository;
import com.metatracker.service.ChecksumService;
import com.metatracker.service.MetadataService;
import java.time.LocalDateTime;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MetadataServiceImpl implements MetadataService {

    private final MetadataObjectRepository metadataObjectRepository;
    private final MetadataVersionRepository metadataVersionRepository;
    private final ChecksumService checksumService;

    /**
     * Creates a metadata service implementation.
     *
     * @param metadataObjectRepository object repository
     * @param metadataVersionRepository version repository
     * @param checksumService checksum service
     */
    public MetadataServiceImpl(
            MetadataObjectRepository metadataObjectRepository,
            MetadataVersionRepository metadataVersionRepository,
            ChecksumService checksumService
    ) {
        this.metadataObjectRepository = metadataObjectRepository;
        this.metadataVersionRepository = metadataVersionRepository;
        this.checksumService = checksumService;
    }

    /**
     * Creates a metadata object and its initial version.
     *
     * @param request create request
     * @return created metadata response
     */
    @Override
    @Transactional
    public MetadataObjectResponse create(CreateMetadataRequest request) {
        metadataObjectRepository.findByNamespaceAndTypeAndName(request.namespace(), request.type(), request.name())
                .ifPresent(existing -> {
                    throw new ChecksumConflictException("Metadata object already exists");
                });
        String username = currentUsername();
        MetadataObject object = MetadataObject.builder()
                .namespace(request.namespace())
                .type(request.type())
                .name(request.name())
                .description(request.description())
                .createdBy(username)
                .active(true)
                .build();
        MetadataObject savedObject = metadataObjectRepository.save(object);
        MetadataVersion version = createVersion(savedObject, 1, request.payload(), request.changeSummary(), username, false, null);
        return toObjectResponse(savedObject, version);
    }

    /**
     * Lists active metadata objects with optional filters.
     *
     * @param namespace optional namespace
     * @param type optional type
     * @param pageable page request
     * @return page of summaries
     */
    @Override
    @Transactional(readOnly = true)
    public Page<MetadataObjectSummaryResponse> list(String namespace, String type, Pageable pageable) {
        return metadataObjectRepository.searchActive(blankToNull(namespace), blankToNull(type), pageable)
                .map(object -> {
                    Integer latest = metadataVersionRepository.findMaxVersionNumber(object);
                    return new MetadataObjectSummaryResponse(
                            object.getId(),
                            object.getNamespace(),
                            object.getType(),
                            object.getName(),
                            object.getDescription(),
                            object.getCreatedBy(),
                            object.getCreatedAt(),
                            object.getUpdatedAt(),
                            latest
                    );
                });
    }

    /**
     * Returns the latest metadata object state.
     *
     * @param namespace object namespace
     * @param type object type
     * @param name object name
     * @return latest metadata response
     */
    @Override
    @Transactional(readOnly = true)
    public MetadataObjectResponse getLatest(String namespace, String type, String name) {
        MetadataObject object = requireActiveObject(namespace, type, name);
        MetadataVersion version = metadataVersionRepository.findTopByMetadataObjectOrderByVersionNumberDesc(object)
                .orElseThrow(() -> new ResourceNotFoundException("No versions found for metadata object"));
        return toObjectResponse(object, version);
    }

    /**
     * Saves a new version for an existing metadata object.
     *
     * @param namespace object namespace
     * @param type object type
     * @param name object name
     * @param request update request
     * @return latest metadata response
     */
    @Override
    @Transactional
    public MetadataObjectResponse update(String namespace, String type, String name, UpdateMetadataRequest request) {
        MetadataObject object = requireActiveObject(namespace, type, name);
        MetadataVersion latest = metadataVersionRepository.findTopByMetadataObjectOrderByVersionNumberDesc(object)
                .orElseThrow(() -> new ResourceNotFoundException("No versions found for metadata object"));
        String newChecksum = checksumService.checksum(request.payload());
        if (latest.getChecksum().equals(newChecksum)) {
            throw new ChecksumConflictException("No changes detected — payload is identical to version " + latest.getVersionNumber());
        }
        object.setUpdatedAt(LocalDateTime.now());
        MetadataVersion version = createVersion(
                object,
                latest.getVersionNumber() + 1,
                request.payload(),
                request.changeSummary(),
                currentUsername(),
                false,
                null
        );
        return toObjectResponse(object, version);
    }

    /**
     * Soft deletes a metadata object without deleting versions.
     *
     * @param namespace object namespace
     * @param type object type
     * @param name object name
     */
    @Override
    @Transactional
    public void softDelete(String namespace, String type, String name) {
        MetadataObject object = requireActiveObject(namespace, type, name);
        object.setActive(false);
        object.setUpdatedAt(LocalDateTime.now());
        metadataObjectRepository.save(object);
    }

    /**
     * Lists version history for an object.
     *
     * @param namespace object namespace
     * @param type object type
     * @param name object name
     * @param pageable page request
     * @return page of history rows
     */
    @Override
    @Transactional(readOnly = true)
    public Page<MetadataHistoryResponse> history(String namespace, String type, String name, Pageable pageable) {
        MetadataObject object = requireActiveObject(namespace, type, name);
        return metadataVersionRepository.findByMetadataObjectOrderByVersionNumberDesc(object, pageable)
                .map(this::toHistoryResponse);
    }

    /**
     * Returns a specific version payload and metadata.
     *
     * @param namespace object namespace
     * @param type object type
     * @param name object name
     * @param versionNumber version number
     * @return version response
     */
    @Override
    @Transactional(readOnly = true)
    public MetadataVersionResponse getVersion(String namespace, String type, String name, Integer versionNumber) {
        MetadataObject object = requireActiveObject(namespace, type, name);
        return toVersionResponse(requireVersion(object, versionNumber));
    }

    /**
     * Finds an active object or throws when it is missing.
     *
     * @param namespace object namespace
     * @param type object type
     * @param name object name
     * @return metadata object
     */
    @Override
    @Transactional(readOnly = true)
    public MetadataObject requireActiveObject(String namespace, String type, String name) {
        return metadataObjectRepository.findByNamespaceAndTypeAndNameAndActiveTrue(namespace, type, name)
                .orElseThrow(() -> new ResourceNotFoundException("Metadata object not found: " + namespace + "/" + type + "/" + name));
    }

    /**
     * Finds a specific version or throws when it is missing.
     *
     * @param metadataObject metadata object
     * @param versionNumber version number
     * @return metadata version
     */
    @Override
    @Transactional(readOnly = true)
    public MetadataVersion requireVersion(MetadataObject metadataObject, Integer versionNumber) {
        return metadataVersionRepository.findByMetadataObjectAndVersionNumber(metadataObject, versionNumber)
                .orElseThrow(() -> new InvalidVersionException("Version " + versionNumber + " does not exist"));
    }

    /**
     * Creates a rollback version from an existing payload.
     *
     * @param metadataObject metadata object
     * @param targetVersion target version
     * @param reason rollback reason
     * @return newly created rollback version
     */
    @Override
    @Transactional
    public MetadataVersion createRollbackVersion(MetadataObject metadataObject, MetadataVersion targetVersion, String reason) {
        MetadataVersion latest = metadataVersionRepository.findTopByMetadataObjectOrderByVersionNumberDesc(metadataObject)
                .orElseThrow(() -> new ResourceNotFoundException("No versions found for metadata object"));
        String checksum = checksumService.checksum(targetVersion.getPayload());
        if (latest.getChecksum().equals(checksum)) {
            throw new ChecksumConflictException("No changes detected — payload is identical to version " + latest.getVersionNumber());
        }
        String summary = "Rollback to version " + targetVersion.getVersionNumber() + ": " + nullToEmpty(reason);
        metadataObject.setUpdatedAt(LocalDateTime.now());
        return createVersion(
                metadataObject,
                latest.getVersionNumber() + 1,
                targetVersion.getPayload(),
                summary,
                currentUsername(),
                true,
                targetVersion.getVersionNumber()
        );
    }

    private MetadataVersion createVersion(
            MetadataObject object,
            int versionNumber,
            com.fasterxml.jackson.databind.JsonNode payload,
            String changeSummary,
            String createdBy,
            boolean rollback,
            Integer rollbackFrom
    ) {
        MetadataVersion version = MetadataVersion.builder()
                .metadataObject(object)
                .versionNumber(versionNumber)
                .payload(payload)
                .checksum(checksumService.checksum(payload))
                .changeSummary(changeSummary)
                .createdBy(createdBy)
                .rollback(rollback)
                .rollbackFrom(rollbackFrom)
                .build();
        return metadataVersionRepository.save(version);
    }

    private MetadataObjectResponse toObjectResponse(MetadataObject object, MetadataVersion version) {
        return new MetadataObjectResponse(
                object.getId(),
                object.getNamespace(),
                object.getType(),
                object.getName(),
                object.getDescription(),
                object.getCreatedBy(),
                object.getCreatedAt(),
                object.getUpdatedAt(),
                version.getVersionNumber(),
                version.getChecksum(),
                version.getPayload(),
                version.getChangeSummary()
        );
    }

    private MetadataVersionResponse toVersionResponse(MetadataVersion version) {
        return new MetadataVersionResponse(
                version.getId(),
                version.getVersionNumber(),
                version.getPayload(),
                version.getChecksum(),
                version.getChangeSummary(),
                version.getCreatedBy(),
                version.getCreatedAt(),
                version.isRollback(),
                version.getRollbackFrom()
        );
    }

    private MetadataHistoryResponse toHistoryResponse(MetadataVersion version) {
        return new MetadataHistoryResponse(
                version.getId(),
                version.getVersionNumber(),
                version.getChecksum(),
                version.getCreatedBy(),
                version.getCreatedAt(),
                version.getChangeSummary(),
                version.isRollback(),
                version.getRollbackFrom()
        );
    }

    private String currentUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getName() == null || "anonymousUser".equals(authentication.getName())) {
            return "system";
        }
        return authentication.getName();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
