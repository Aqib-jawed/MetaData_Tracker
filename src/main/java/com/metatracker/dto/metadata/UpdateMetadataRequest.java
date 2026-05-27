package com.metatracker.dto.metadata;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateMetadataRequest(
        @NotNull JsonNode payload,
        @Size(max = 4000) String changeSummary
) {
}
