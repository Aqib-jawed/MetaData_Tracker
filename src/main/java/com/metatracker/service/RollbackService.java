package com.metatracker.service;

import com.metatracker.dto.metadata.RollbackRequest;
import com.metatracker.dto.metadata.RollbackResponse;

public interface RollbackService {

    /**
     * Rolls a metadata object back by creating a new version from a target version.
     *
     * @param namespace object namespace
     * @param type object type
     * @param name object name
     * @param request rollback request
     * @return rollback response
     */
    RollbackResponse rollback(String namespace, String type, String name, RollbackRequest request);
}
