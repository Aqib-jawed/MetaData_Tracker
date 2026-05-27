package com.metatracker.dto.metadata;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateMetadataRequest(
        @NotBlank @Size(max = 100) String namespace,
        @NotBlank @Size(max = 100) String type,
        @NotBlank @Size(max = 255) String name,
        @Size(max = 4000) String description,
        @NotNull JsonNode payload,
        @Size(max = 4000) String changeSummary
) {
}
