package com.metatracker.dto.metadata;

import java.time.LocalDateTime;
import java.util.UUID;

public record MetadataObjectSummaryResponse(
        UUID id,
        String namespace,
        String type,
        String name,
        String description,
        String createdBy,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        Integer latestVersionNumber
) {
}
