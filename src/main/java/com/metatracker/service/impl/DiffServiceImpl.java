package com.metatracker.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.metatracker.dto.metadata.DiffResponse;
import com.metatracker.dto.metadata.DiffResult;
import com.metatracker.entity.DiffCache;
import com.metatracker.entity.MetadataObject;
import com.metatracker.entity.MetadataVersion;
import com.metatracker.exception.InvalidVersionException;
import com.metatracker.repository.DiffCacheRepository;
import com.metatracker.service.DiffEngine;
import com.metatracker.service.DiffService;
import com.metatracker.service.MetadataService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DiffServiceImpl implements DiffService {

    private final MetadataService metadataService;
    private final DiffEngine diffEngine;
    private final DiffCacheRepository diffCacheRepository;
    private final ObjectMapper objectMapper;

    /**
     * Creates a diff service implementation.
     *
     * @param metadataService metadata service
     * @param diffEngine diff engine
     * @param diffCacheRepository diff cache repository
     * @param objectMapper object mapper
     */
    public DiffServiceImpl(
            MetadataService metadataService,
            DiffEngine diffEngine,
            DiffCacheRepository diffCacheRepository,
            ObjectMapper objectMapper
    ) {
        this.metadataService = metadataService;
        this.diffEngine = diffEngine;
        this.diffCacheRepository = diffCacheRepository;
        this.objectMapper = objectMapper;
    }

    /**
     * Returns a cached or freshly computed diff for two versions.
     *
     * @param namespace object namespace
     * @param type object type
     * @param name object name
     * @param fromVersion source version
     * @param toVersion target version
     * @return diff response
     */
    @Override
    @Transactional
    public DiffResponse diff(String namespace, String type, String name, Integer fromVersion, Integer toVersion) {
        if (fromVersion == null || toVersion == null || fromVersion < 1 || toVersion < 1) {
            throw new InvalidVersionException("Version numbers must be positive");
        }
        MetadataObject object = metadataService.requireActiveObject(namespace, type, name);
        return diffCacheRepository.findByMetadataObjectAndVersionFromAndVersionTo(object, fromVersion, toVersion)
                .map(cache -> toResponse(fromVersion, toVersion, objectMapper.convertValue(cache.getDiffResult(), DiffResult.class)))
                .orElseGet(() -> computeAndCache(object, fromVersion, toVersion));
    }

    private DiffResponse computeAndCache(MetadataObject object, Integer fromVersion, Integer toVersion) {
        MetadataVersion from = metadataService.requireVersion(object, fromVersion);
        MetadataVersion to = metadataService.requireVersion(object, toVersion);
        DiffResult result = diffEngine.diff(from.getPayload(), to.getPayload());
        JsonNode resultJson = objectMapper.valueToTree(result);
        diffCacheRepository.save(DiffCache.builder()
                .metadataObject(object)
                .versionFrom(fromVersion)
                .versionTo(toVersion)
                .diffResult(resultJson)
                .build());
        return toResponse(fromVersion, toVersion, result);
    }

    private DiffResponse toResponse(Integer fromVersion, Integer toVersion, DiffResult result) {
        return new DiffResponse(fromVersion, toVersion, result.changes().size(), result.changes());
    }
}
