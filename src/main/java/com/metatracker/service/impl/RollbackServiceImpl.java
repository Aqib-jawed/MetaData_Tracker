package com.metatracker.service.impl;

import com.metatracker.dto.metadata.RollbackRequest;
import com.metatracker.dto.metadata.RollbackResponse;
import com.metatracker.entity.MetadataObject;
import com.metatracker.entity.MetadataVersion;
import com.metatracker.service.MetadataService;
import com.metatracker.service.RollbackService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RollbackServiceImpl implements RollbackService {

    private final MetadataService metadataService;

    /**
     * Creates a rollback service implementation.
     *
     * @param metadataService metadata service
     */
    public RollbackServiceImpl(MetadataService metadataService) {
        this.metadataService = metadataService;
    }

    /**
     * Rolls a metadata object back by creating a new version from a target version.
     *
     * @param namespace object namespace
     * @param type object type
     * @param name object name
     * @param request rollback request
     * @return rollback response
     */
    @Override
    @Transactional
    public RollbackResponse rollback(String namespace, String type, String name, RollbackRequest request) {
        MetadataObject object = metadataService.requireActiveObject(namespace, type, name);
        MetadataVersion target = metadataService.requireVersion(object, request.targetVersion());
        MetadataVersion created = metadataService.createRollbackVersion(object, target, request.reason());
        return new RollbackResponse(
                created.getId(),
                created.getVersionNumber(),
                created.isRollback(),
                created.getRollbackFrom(),
                created.getChangeSummary(),
                created.getChecksum(),
                created.getPayload(),
                created.getCreatedAt()
        );
    }
}
