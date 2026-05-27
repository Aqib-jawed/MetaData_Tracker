package com.metatracker.service;

import com.fasterxml.jackson.databind.JsonNode;

public interface ChecksumService {

    /**
     * Computes the SHA-256 checksum for canonical JSON with sorted keys.
     *
     * @param payload JSON payload
     * @return lower-case hexadecimal SHA-256 checksum
     */
    String checksum(JsonNode payload);

    /**
     * Converts JSON into a canonical string with keys sorted at every nesting level.
     *
     * @param payload JSON payload
     * @return canonical JSON string
     */
    String canonicalJson(JsonNode payload);
}
