package com.metatracker.dto.metadata;

import java.util.List;

public record DiffResult(List<DiffEntry> changes) {
}
