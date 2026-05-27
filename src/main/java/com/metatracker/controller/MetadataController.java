package com.metatracker.controller;

import com.metatracker.dto.metadata.CreateMetadataRequest;
import com.metatracker.dto.metadata.DiffResponse;
import com.metatracker.dto.metadata.MetadataHistoryResponse;
import com.metatracker.dto.metadata.MetadataObjectResponse;
import com.metatracker.dto.metadata.MetadataObjectSummaryResponse;
import com.metatracker.dto.metadata.MetadataVersionResponse;
import com.metatracker.dto.metadata.RollbackRequest;
import com.metatracker.dto.metadata.RollbackResponse;
import com.metatracker.dto.metadata.UpdateMetadataRequest;
import com.metatracker.service.DiffService;
import com.metatracker.service.MetadataService;
import com.metatracker.service.RollbackService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/metadata")
@Tag(name = "Metadata", description = "Versioned JSON metadata operations")
public class MetadataController {

    private final MetadataService metadataService;
    private final DiffService diffService;
    private final RollbackService rollbackService;

    /**
     * Creates a metadata controller.
     *
     * @param metadataService metadata service
     * @param diffService diff service
     * @param rollbackService rollback service
     */
    public MetadataController(MetadataService metadataService, DiffService diffService, RollbackService rollbackService) {
        this.metadataService = metadataService;
        this.diffService = diffService;
        this.rollbackService = rollbackService;
    }

    /**
     * Creates a metadata object and version one.
     *
     * @param request create request
     * @return created metadata object
     */
    @PostMapping
    @Operation(summary = "Create metadata object")
    @ApiResponse(responseCode = "201", description = "Created")
    @ApiResponse(responseCode = "400", description = "Invalid request")
    public ResponseEntity<MetadataObjectResponse> create(@Valid @RequestBody CreateMetadataRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(metadataService.create(request));
    }

    /**
     * Lists metadata objects with optional filters.
     *
     * @param namespace optional namespace
     * @param type optional type
     * @param pageable page request
     * @return page of metadata summaries
     */
    @GetMapping
    @Operation(summary = "List metadata objects")
    @ApiResponse(responseCode = "200", description = "Listed")
    public ResponseEntity<Page<MetadataObjectSummaryResponse>> list(
            @RequestParam(required = false) String namespace,
            @RequestParam(required = false) String type,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(metadataService.list(namespace, type, pageable));
    }

    /**
     * Returns the current metadata object state.
     *
     * @param namespace object namespace
     * @param type object type
     * @param name object name
     * @return metadata object response
     */
    @GetMapping("/{namespace}/{type}/{name}")
    @Operation(summary = "Get current metadata payload")
    @ApiResponse(responseCode = "200", description = "Found")
    @ApiResponse(responseCode = "404", description = "Metadata object not found")
    public ResponseEntity<MetadataObjectResponse> getLatest(
            @PathVariable String namespace,
            @PathVariable String type,
            @PathVariable String name
    ) {
        return ResponseEntity.ok(metadataService.getLatest(namespace, type, name));
    }

    /**
     * Saves a new metadata version.
     *
     * @param namespace object namespace
     * @param type object type
     * @param name object name
     * @param request update request
     * @return updated metadata response
     */
    @PutMapping("/{namespace}/{type}/{name}")
    @Operation(summary = "Update metadata payload")
    @ApiResponse(responseCode = "200", description = "Updated")
    @ApiResponse(responseCode = "409", description = "No changes detected")
    public ResponseEntity<MetadataObjectResponse> update(
            @PathVariable String namespace,
            @PathVariable String type,
            @PathVariable String name,
            @Valid @RequestBody UpdateMetadataRequest request
    ) {
        return ResponseEntity.ok(metadataService.update(namespace, type, name, request));
    }

    /**
     * Soft deletes a metadata object.
     *
     * @param namespace object namespace
     * @param type object type
     * @param name object name
     * @return no content response
     */
    @DeleteMapping("/{namespace}/{type}/{name}")
    @Operation(summary = "Soft delete metadata object")
    @ApiResponse(responseCode = "204", description = "Deleted")
    @ApiResponse(responseCode = "404", description = "Metadata object not found")
    public ResponseEntity<Void> delete(
            @PathVariable String namespace,
            @PathVariable String type,
            @PathVariable String name
    ) {
        metadataService.softDelete(namespace, type, name);
        return ResponseEntity.noContent().build();
    }

    /**
     * Lists all versions for a metadata object.
     *
     * @param namespace object namespace
     * @param type object type
     * @param name object name
     * @param pageable page request
     * @return version history page
     */
    @GetMapping("/{namespace}/{type}/{name}/history")
    @Operation(summary = "List metadata history")
    @ApiResponse(responseCode = "200", description = "History listed")
    public ResponseEntity<Page<MetadataHistoryResponse>> history(
            @PathVariable String namespace,
            @PathVariable String type,
            @PathVariable String name,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(metadataService.history(namespace, type, name, pageable));
    }

    /**
     * Returns a specific metadata version.
     *
     * @param namespace object namespace
     * @param type object type
     * @param name object name
     * @param versionNumber version number
     * @return version response
     */
    @GetMapping("/{namespace}/{type}/{name}/versions/{versionNumber}")
    @Operation(summary = "Get metadata version")
    @ApiResponse(responseCode = "200", description = "Version found")
    @ApiResponse(responseCode = "400", description = "Invalid version")
    public ResponseEntity<MetadataVersionResponse> version(
            @PathVariable String namespace,
            @PathVariable String type,
            @PathVariable String name,
            @PathVariable Integer versionNumber
    ) {
        return ResponseEntity.ok(metadataService.getVersion(namespace, type, name, versionNumber));
    }

    /**
     * Returns a diff between two metadata versions.
     *
     * @param namespace object namespace
     * @param type object type
     * @param name object name
     * @param fromVersion source version
     * @param toVersion target version
     * @return diff response
     */
    @GetMapping("/{namespace}/{type}/{name}/diff")
    @Operation(summary = "Diff two metadata versions")
    @ApiResponse(responseCode = "200", description = "Diff returned")
    @ApiResponse(responseCode = "400", description = "Invalid version")
    public ResponseEntity<DiffResponse> diff(
            @PathVariable String namespace,
            @PathVariable String type,
            @PathVariable String name,
            @RequestParam(name = "from") Integer fromVersion,
            @RequestParam(name = "to") Integer toVersion
    ) {
        return ResponseEntity.ok(diffService.diff(namespace, type, name, fromVersion, toVersion));
    }

    /**
     * Rolls back by creating a new version from a target version.
     *
     * @param namespace object namespace
     * @param type object type
     * @param name object name
     * @param request rollback request
     * @return rollback response
     */
    @PostMapping("/{namespace}/{type}/{name}/rollback")
    @Operation(summary = "Rollback metadata")
    @ApiResponse(responseCode = "200", description = "Rollback version created")
    @ApiResponse(responseCode = "400", description = "Invalid target version")
    public ResponseEntity<RollbackResponse> rollback(
            @PathVariable String namespace,
            @PathVariable String type,
            @PathVariable String name,
            @Valid @RequestBody RollbackRequest request
    ) {
        return ResponseEntity.ok(rollbackService.rollback(namespace, type, name, request));
    }
}
