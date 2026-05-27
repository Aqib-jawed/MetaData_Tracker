package com.metatracker.dto.metadata;

import com.metatracker.entity.ChangeType;

public record DiffEntry(
        String path,
        ChangeType changeType,
        String oldValue,
        String newValue
) {
}
