package com.metatracker.dto.metadata;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.LocalDateTime;
import java.util.UUID;

public record RollbackResponse(
        UUID versionId,
        Integer versionNumber,
        boolean isRollback,
        Integer rollbackFrom,
        String changeSummary,
        String checksum,
        JsonNode payload,
        LocalDateTime createdAt
) {
}
