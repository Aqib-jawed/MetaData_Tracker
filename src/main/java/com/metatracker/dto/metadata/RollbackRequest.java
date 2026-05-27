package com.metatracker.dto.metadata;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RollbackRequest(
        @NotNull @Min(1) Integer targetVersion,
        @Size(max = 4000) String reason
) {
}
