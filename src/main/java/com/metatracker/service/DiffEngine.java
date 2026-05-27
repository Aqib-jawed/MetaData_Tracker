package com.metatracker.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.metatracker.dto.metadata.DiffResult;

public interface DiffEngine {

    /**
     * Compares two JSON payloads and returns field-level changes.
     *
     * @param from source payload
     * @param to target payload
     * @return computed diff result
     */
    DiffResult diff(JsonNode from, JsonNode to);
}
