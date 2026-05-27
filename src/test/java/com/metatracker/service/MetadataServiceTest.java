package com.metatracker.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.metatracker.dto.metadata.CreateMetadataRequest;
import com.metatracker.dto.metadata.MetadataObjectResponse;
import com.metatracker.dto.metadata.UpdateMetadataRequest;
import com.metatracker.entity.MetadataObject;
import com.metatracker.entity.MetadataVersion;
import com.metatracker.exception.ChecksumConflictException;
import com.metatracker.repository.MetadataObjectRepository;
import com.metatracker.repository.MetadataVersionRepository;
import com.metatracker.service.impl.MetadataServiceImpl;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MetadataServiceTest {

    @Mock
    private MetadataObjectRepository metadataObjectRepository;

    @Mock
    private MetadataVersionRepository metadataVersionRepository;

    @Mock
    private ChecksumService checksumService;

    private MetadataService metadataService;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        metadataService = new MetadataServiceImpl(metadataObjectRepository, metadataVersionRepository, checksumService);
    }

    @Test
    void testCreateMetadataCreatesVersionOne() throws Exception {
        JsonNode payload = json("{\"name\":\"Account\"}");
        when(metadataObjectRepository.findByNamespaceAndTypeAndName("salesforce", "FieldDefinition", "Account__c"))
                .thenReturn(Optional.empty());
        when(metadataObjectRepository.save(any(MetadataObject.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(checksumService.checksum(payload)).thenReturn("checksum-1");
        when(metadataVersionRepository.save(any(MetadataVersion.class))).thenAnswer(invocation -> invocation.getArgument(0));

        MetadataObjectResponse response = metadataService.create(new CreateMetadataRequest(
                "salesforce",
                "FieldDefinition",
                "Account__c",
                "Field",
                payload,
                "initial"
        ));

        assertThat(response.latestVersionNumber()).isEqualTo(1);
        assertThat(response.checksum()).isEqualTo("checksum-1");
    }

    @Test
    void testUpdateMetadataIncrementsVersion() throws Exception {
        MetadataObject object = object();
        MetadataVersion latest = version(object, 1, "old", json("{\"label\":\"Old\"}"));
        JsonNode payload = json("{\"label\":\"New\"}");
        when(metadataObjectRepository.findByNamespaceAndTypeAndNameAndActiveTrue("salesforce", "FieldDefinition", "Account__c"))
                .thenReturn(Optional.of(object));
        when(metadataVersionRepository.findTopByMetadataObjectOrderByVersionNumberDesc(object)).thenReturn(Optional.of(latest));
        when(checksumService.checksum(payload)).thenReturn("new");
        when(metadataVersionRepository.save(any(MetadataVersion.class))).thenAnswer(invocation -> invocation.getArgument(0));

        MetadataObjectResponse response = metadataService.update(
                "salesforce",
                "FieldDefinition",
                "Account__c",
                new UpdateMetadataRequest(payload, "changed label")
        );

        assertThat(response.latestVersionNumber()).isEqualTo(2);
        assertThat(response.checksum()).isEqualTo("new");
    }

    @Test
    void testUpdateWithIdenticalPayloadThrowsChecksumConflict() throws Exception {
        MetadataObject object = object();
        JsonNode payload = json("{\"label\":\"Same\"}");
        MetadataVersion latest = version(object, 3, "same", payload);
        when(metadataObjectRepository.findByNamespaceAndTypeAndNameAndActiveTrue("salesforce", "FieldDefinition", "Account__c"))
                .thenReturn(Optional.of(object));
        when(metadataVersionRepository.findTopByMetadataObjectOrderByVersionNumberDesc(object)).thenReturn(Optional.of(latest));
        when(checksumService.checksum(payload)).thenReturn("same");

        assertThatThrownBy(() -> metadataService.update(
                "salesforce",
                "FieldDefinition",
                "Account__c",
                new UpdateMetadataRequest(payload, "same")
        )).isInstanceOf(ChecksumConflictException.class)
                .hasMessage("No changes detected — payload is identical to version 3");
    }

    @Test
    void testSoftDeleteSetsIsActiveFalse() {
        MetadataObject object = object();
        when(metadataObjectRepository.findByNamespaceAndTypeAndNameAndActiveTrue("salesforce", "FieldDefinition", "Account__c"))
                .thenReturn(Optional.of(object));

        metadataService.softDelete("salesforce", "FieldDefinition", "Account__c");

        ArgumentCaptor<MetadataObject> captor = ArgumentCaptor.forClass(MetadataObject.class);
        verify(metadataObjectRepository).save(captor.capture());
        assertThat(captor.getValue().isActive()).isFalse();
    }

    @Test
    void testGetLatestReturnsHighestVersionNumber() throws Exception {
        MetadataObject object = object();
        MetadataVersion latest = version(object, 7, "latest", json("{\"label\":\"Latest\"}"));
        when(metadataObjectRepository.findByNamespaceAndTypeAndNameAndActiveTrue("salesforce", "FieldDefinition", "Account__c"))
                .thenReturn(Optional.of(object));
        when(metadataVersionRepository.findTopByMetadataObjectOrderByVersionNumberDesc(object)).thenReturn(Optional.of(latest));

        MetadataObjectResponse response = metadataService.getLatest("salesforce", "FieldDefinition", "Account__c");

        assertThat(response.latestVersionNumber()).isEqualTo(7);
    }

    private MetadataObject object() {
        return MetadataObject.builder()
                .namespace("salesforce")
                .type("FieldDefinition")
                .name("Account__c")
                .description("Field")
                .createdBy("admin")
                .active(true)
                .build();
    }

    private MetadataVersion version(MetadataObject object, int versionNumber, String checksum, JsonNode payload) {
        return MetadataVersion.builder()
                .metadataObject(object)
                .versionNumber(versionNumber)
                .checksum(checksum)
                .payload(payload)
                .createdBy("admin")
                .build();
    }

    private JsonNode json(String value) throws Exception {
        return objectMapper.readTree(value);
    }
}
