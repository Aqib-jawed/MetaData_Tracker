package com.metatracker.service;

import com.metatracker.dto.metadata.DiffResponse;

public interface DiffService {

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
    DiffResponse diff(String namespace, String type, String name, Integer fromVersion, Integer toVersion);
}
