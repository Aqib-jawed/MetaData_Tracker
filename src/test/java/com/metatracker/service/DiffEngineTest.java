package com.metatracker.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.metatracker.dto.metadata.DiffResult;
import com.metatracker.entity.ChangeType;
import com.metatracker.service.impl.JacksonDiffEngine;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DiffEngineTest {

    private ObjectMapper objectMapper;
    private DiffEngine diffEngine;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        diffEngine = new JacksonDiffEngine();
    }

    @Test
    void testSimpleFieldModification() throws Exception {
        DiffResult result = diff(json("{\"apiName\":\"Old__c\"}"), json("{\"apiName\":\"New__c\"}"));

        assertThat(result.changes()).hasSize(1);
        assertThat(result.changes().getFirst().path()).isEqualTo("apiName");
        assertThat(result.changes().getFirst().changeType()).isEqualTo(ChangeType.MODIFIED);
        assertThat(result.changes().getFirst().oldValue()).isEqualTo("Old__c");
        assertThat(result.changes().getFirst().newValue()).isEqualTo("New__c");
    }

    @Test
    void testFieldAdded() throws Exception {
        DiffResult result = diff(json("{\"name\":\"Field\"}"), json("{\"name\":\"Field\",\"required\":true}"));

        assertThat(result.changes()).singleElement().satisfies(change -> {
            assertThat(change.path()).isEqualTo("required");
            assertThat(change.changeType()).isEqualTo(ChangeType.ADDED);
            assertThat(change.oldValue()).isNull();
            assertThat(change.newValue()).isEqualTo("true");
        });
    }

    @Test
    void testFieldRemoved() throws Exception {
        DiffResult result = diff(json("{\"name\":\"Field\",\"deprecated\":true}"), json("{\"name\":\"Field\"}"));

        assertThat(result.changes()).singleElement().satisfies(change -> {
            assertThat(change.path()).isEqualTo("deprecated");
            assertThat(change.changeType()).isEqualTo(ChangeType.REMOVED);
            assertThat(change.oldValue()).isEqualTo("true");
            assertThat(change.newValue()).isNull();
        });
    }

    @Test
    void testNestedObjectDiff() throws Exception {
        DiffResult result = diff(
                json("{\"security\":{\"editable\":true,\"readable\":true}}"),
                json("{\"security\":{\"editable\":false,\"readable\":true}}")
        );

        assertThat(result.changes()).singleElement().satisfies(change -> {
            assertThat(change.path()).isEqualTo("security.editable");
            assertThat(change.changeType()).isEqualTo(ChangeType.MODIFIED);
        });
    }

    @Test
    void testIdenticalPayloadsReturnEmptyDiff() throws Exception {
        DiffResult result = diff(json("{\"name\":\"Field\"}"), json("{\"name\":\"Field\"}"));

        assertThat(result.changes()).isEmpty();
    }

    @Test
    void testArrayElementChange() throws Exception {
        DiffResult result = diff(
                json("{\"fields\":[\"Name\",\"Amount\"]}"),
                json("{\"fields\":[\"Name\",\"CloseDate\"]}")
        );

        assertThat(result.changes()).singleElement().satisfies(change -> {
            assertThat(change.path()).isEqualTo("fields[1]");
            assertThat(change.changeType()).isEqualTo(ChangeType.MODIFIED);
            assertThat(change.oldValue()).isEqualTo("Amount");
            assertThat(change.newValue()).isEqualTo("CloseDate");
        });
    }

    @Test
    void testNullValueHandling() throws Exception {
        DiffResult result = diff(json("{\"helpText\":null}"), json("{\"helpText\":\"Visible to admins\"}"));

        assertThat(result.changes()).singleElement().satisfies(change -> {
            assertThat(change.path()).isEqualTo("helpText");
            assertThat(change.changeType()).isEqualTo(ChangeType.MODIFIED);
            assertThat(change.oldValue()).isNull();
            assertThat(change.newValue()).isEqualTo("Visible to admins");
        });
    }

    private DiffResult diff(JsonNode from, JsonNode to) {
        return diffEngine.diff(from, to);
    }

    private JsonNode json(String value) throws Exception {
        return objectMapper.readTree(value);
    }
}
