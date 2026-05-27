package com.metatracker.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.metatracker.dto.metadata.RollbackRequest;
import com.metatracker.dto.metadata.RollbackResponse;
import com.metatracker.entity.MetadataObject;
import com.metatracker.entity.MetadataVersion;
import com.metatracker.exception.InvalidVersionException;
import com.metatracker.service.impl.RollbackServiceImpl;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RollbackServiceTest {

    @Mock
    private MetadataService metadataService;

    private RollbackService rollbackService;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        rollbackService = new RollbackServiceImpl(metadataService);
        objectMapper = new ObjectMapper();
    }

    @Test
    void testRollbackCreatesNewVersion() throws Exception {
        MetadataObject object = object();
        MetadataVersion target = version(object, 1, false, null, json("{\"label\":\"Stable\"}"));
        MetadataVersion created = version(object, 3, true, 1, target.getPayload());
        when(metadataService.requireActiveObject("salesforce", "FieldDefinition", "Account__c")).thenReturn(object);
        when(metadataService.requireVersion(object, 1)).thenReturn(target);
        when(metadataService.createRollbackVersion(object, target, "Revert bad deploy")).thenReturn(created);

        RollbackResponse response = rollbackService.rollback(
                "salesforce",
                "FieldDefinition",
                "Account__c",
                new RollbackRequest(1, "Revert bad deploy")
        );

        assertThat(response.versionNumber()).isEqualTo(3);
        assertThat(response.rollbackFrom()).isEqualTo(1);
    }

    @Test
    void testRollbackSetsIsRollbackTrue() throws Exception {
        MetadataObject object = object();
        MetadataVersion target = version(object, 2, false, null, json("{\"label\":\"Stable\"}"));
        MetadataVersion created = version(object, 4, true, 2, target.getPayload());
        when(metadataService.requireActiveObject("salesforce", "FieldDefinition", "Account__c")).thenReturn(object);
        when(metadataService.requireVersion(object, 2)).thenReturn(target);
        when(metadataService.createRollbackVersion(object, target, "safe state")).thenReturn(created);

        RollbackResponse response = rollbackService.rollback(
                "salesforce",
                "FieldDefinition",
                "Account__c",
                new RollbackRequest(2, "safe state")
        );

        assertThat(response.isRollback()).isTrue();
    }

    @Test
    void testRollbackToNonExistentVersionThrows() {
        MetadataObject object = object();
        when(metadataService.requireActiveObject("salesforce", "FieldDefinition", "Account__c")).thenReturn(object);
        when(metadataService.requireVersion(object, 99)).thenThrow(new InvalidVersionException("Version 99 does not exist"));

        assertThatThrownBy(() -> rollbackService.rollback(
                "salesforce",
                "FieldDefinition",
                "Account__c",
                new RollbackRequest(99, "missing")
        )).isInstanceOf(InvalidVersionException.class);
    }

    @Test
    void testHistoryPreservedAfterRollback() throws Exception {
        MetadataObject object = object();
        MetadataVersion target = version(object, 1, false, null, json("{\"label\":\"Original\"}"));
        MetadataVersion created = version(object, 5, true, 1, target.getPayload());
        when(metadataService.requireActiveObject("salesforce", "FieldDefinition", "Account__c")).thenReturn(object);
        when(metadataService.requireVersion(object, 1)).thenReturn(target);
        when(metadataService.createRollbackVersion(object, target, "restore original")).thenReturn(created);

        rollbackService.rollback("salesforce", "FieldDefinition", "Account__c", new RollbackRequest(1, "restore original"));

        verify(metadataService).createRollbackVersion(object, target, "restore original");
        assertThat(target.getVersionNumber()).isEqualTo(1);
        assertThat(created.getVersionNumber()).isEqualTo(5);
    }

    private MetadataObject object() {
        return MetadataObject.builder()
                .id(UUID.randomUUID())
                .namespace("salesforce")
                .type("FieldDefinition")
                .name("Account__c")
                .createdBy("admin")
                .active(true)
                .build();
    }

    private MetadataVersion version(MetadataObject object, int number, boolean rollback, Integer rollbackFrom, JsonNode payload) {
        return MetadataVersion.builder()
                .id(UUID.randomUUID())
                .metadataObject(object)
                .versionNumber(number)
                .payload(payload)
                .checksum("checksum-" + number)
                .changeSummary(rollback ? "Rollback to version " + rollbackFrom + ": reason" : "normal")
                .createdBy("admin")
                .rollback(rollback)
                .rollbackFrom(rollbackFrom)
                .build();
    }

    private JsonNode json(String value) throws Exception {
        return objectMapper.readTree(value);
    }
}
