package com.metatracker.dto.metadata;

import java.time.LocalDateTime;
import java.util.UUID;

public record MetadataHistoryResponse(
        UUID id,
        Integer versionNumber,
        String checksum,
        String createdBy,
        LocalDateTime createdAt,
        String changeSummary,
        boolean isRollback,
        Integer rollbackFrom
) {
}
