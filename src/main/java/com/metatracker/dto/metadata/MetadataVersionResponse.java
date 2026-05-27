package com.metatracker.dto.metadata;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.LocalDateTime;
import java.util.UUID;

public record MetadataVersionResponse(
        UUID id,
        Integer versionNumber,
        JsonNode payload,
        String checksum,
        String changeSummary,
        String createdBy,
        LocalDateTime createdAt,
        boolean isRollback,
        Integer rollbackFrom
) {
}
