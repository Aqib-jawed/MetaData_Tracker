package com.metatracker.dto.metadata;

import java.util.List;

public record DiffResponse(
        Integer fromVersion,
        Integer toVersion,
        int totalChanges,
        List<DiffEntry> changes
) {
}
