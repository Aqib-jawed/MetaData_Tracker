package com.metatracker.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.metatracker.dto.metadata.CreateMetadataRequest;
import com.metatracker.dto.metadata.MetadataObjectResponse;
import com.metatracker.dto.metadata.UpdateMetadataRequest;
import com.metatracker.exception.ChecksumConflictException;
import com.metatracker.exception.ResourceNotFoundException;
import com.metatracker.security.JwtAuthenticationFilter;
import com.metatracker.service.DiffService;
import com.metatracker.service.MetadataService;
import com.metatracker.service.RollbackService;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(
        controllers = MetadataController.class,
        excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = JwtAuthenticationFilter.class)
)
@AutoConfigureMockMvc(addFilters = false)
class MetadataControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private MetadataService metadataService;

    @MockBean
    private DiffService diffService;

    @MockBean
    private RollbackService rollbackService;

    private JsonNode payload;

    @BeforeEach
    void setUp() throws Exception {
        payload = objectMapper.readTree("{\"label\":\"Account Health Score\"}");
    }

    @Test
    void testCreateMetadataReturns201() throws Exception {
        CreateMetadataRequest request = new CreateMetadataRequest(
                "salesforce",
                "FieldDefinition",
                "Account_Health_Score__c",
                "Field",
                payload,
                "initial"
        );
        when(metadataService.create(any(CreateMetadataRequest.class))).thenReturn(response());

        mockMvc.perform(post("/api/metadata")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());
    }

    @Test
    void testCreateMetadataWithInvalidBodyReturns400() throws Exception {
        String invalidBody = """
                {
                  "namespace": "",
                  "type": "FieldDefinition",
                  "name": "Account_Health_Score__c",
                  "payload": null
                }
                """;

        mockMvc.perform(post("/api/metadata")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidBody))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testUpdateIdenticalPayloadReturns409() throws Exception {
        doThrow(new ChecksumConflictException("No changes detected — payload is identical to version 2"))
                .when(metadataService)
                .update(eq("salesforce"), eq("FieldDefinition"), eq("Account_Health_Score__c"), any(UpdateMetadataRequest.class));

        mockMvc.perform(put("/api/metadata/salesforce/FieldDefinition/Account_Health_Score__c")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"payload\":{\"label\":\"Account Health Score\"},\"changeSummary\":\"same\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void testGetNonExistentObjectReturns404() throws Exception {
        when(metadataService.getLatest("salesforce", "FieldDefinition", "Missing__c"))
                .thenThrow(new ResourceNotFoundException("Metadata object not found"));

        mockMvc.perform(get("/api/metadata/salesforce/FieldDefinition/Missing__c"))
                .andExpect(status().isNotFound());
    }

    private MetadataObjectResponse response() {
        return new MetadataObjectResponse(
                UUID.randomUUID(),
                "salesforce",
                "FieldDefinition",
                "Account_Health_Score__c",
                "Field",
                "admin",
                LocalDateTime.now(),
                LocalDateTime.now(),
                1,
                "checksum",
                payload,
                "initial"
        );
    }
}
