package com.metatracker.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.metatracker.dto.metadata.DiffEntry;
import com.metatracker.dto.metadata.DiffResult;
import com.metatracker.entity.ChangeType;
import com.metatracker.service.DiffEngine;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class JacksonDiffEngine implements DiffEngine {

    /**
     * Compares two JSON payloads and returns field-level changes.
     *
     * @param from source payload
     * @param to target payload
     * @return computed diff result
     */
    @Override
    public DiffResult diff(JsonNode from, JsonNode to) {
        List<DiffEntry> changes = new ArrayList<>();
        compare("", from, to, changes);
        return new DiffResult(changes);
    }

    private void compare(String path, JsonNode from, JsonNode to, List<DiffEntry> changes) {
        if (Objects.equals(from, to)) {
            return;
        }
        if (from == null || from.isMissingNode()) {
            changes.add(new DiffEntry(path, ChangeType.ADDED, null, stringify(to)));
            return;
        }
        if (to == null || to.isMissingNode()) {
            changes.add(new DiffEntry(path, ChangeType.REMOVED, stringify(from), null));
            return;
        }
        if (from.isObject() && to.isObject()) {
            compareObjects(path, from, to, changes);
            return;
        }
        if (from.isArray() && to.isArray()) {
            compareArrays(path, from, to, changes);
            return;
        }
        if (!from.equals(to)) {
            changes.add(new DiffEntry(path, ChangeType.MODIFIED, stringify(from), stringify(to)));
        }
    }

    private void compareObjects(String path, JsonNode from, JsonNode to, List<DiffEntry> changes) {
        Set<String> fields = new HashSet<>();
        Iterator<String> fromNames = from.fieldNames();
        fromNames.forEachRemaining(fields::add);
        Iterator<String> toNames = to.fieldNames();
        toNames.forEachRemaining(fields::add);
        fields.stream().sorted().forEach(field -> compare(childPath(path, field), from.get(field), to.get(field), changes));
    }

    private void compareArrays(String path, JsonNode from, JsonNode to, List<DiffEntry> changes) {
        int max = Math.max(from.size(), to.size());
        for (int index = 0; index < max; index++) {
            JsonNode left = index < from.size() ? from.get(index) : null;
            JsonNode right = index < to.size() ? to.get(index) : null;
            compare(childPath(path, "[" + index + "]"), left, right, changes);
        }
    }

    private String childPath(String parent, String child) {
        if (parent == null || parent.isBlank()) {
            return child;
        }
        if (child.startsWith("[")) {
            return parent + child;
        }
        return parent + "." + child;
    }

    private String stringify(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        if (node.isTextual()) {
            return node.asText();
        }
        return node.toString();
    }
}
