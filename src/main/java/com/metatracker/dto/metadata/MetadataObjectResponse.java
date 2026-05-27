package com.metatracker.dto.metadata;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.LocalDateTime;
import java.util.UUID;

public record MetadataObjectResponse(
        UUID id,
        String namespace,
        String type,
        String name,
        String description,
        String createdBy,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        Integer latestVersionNumber,
        String checksum,
        JsonNode payload,
        String changeSummary
) {
}
