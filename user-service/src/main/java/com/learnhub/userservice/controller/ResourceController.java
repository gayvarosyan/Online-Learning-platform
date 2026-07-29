package com.learnhub.userservice.controller;

import com.learnhub.userservice.dto.CreateFolderRequest;
import com.learnhub.userservice.dto.PageResponse;
import com.learnhub.userservice.dto.RenameResourceRequest;
import com.learnhub.userservice.dto.ResourceItemResponse;
import com.learnhub.userservice.service.ResourceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/resources")
@RequiredArgsConstructor
@Tag(name = "Resource", description = "Instructor personal cloud storage operations")
public class ResourceController {

    private final ResourceService resourceService;

    @GetMapping
    @Operation(summary = "List (or search) an instructor's files and folders")
    public ResponseEntity<PageResponse<ResourceItemResponse>> list(
            @RequestParam Long ownerId,
            @RequestParam(required = false) Long parentId,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "name", direction = Sort.Direction.ASC) Pageable pageable) {
        return ResponseEntity.ok(resourceService.list(ownerId, parentId, search, pageable));
    }

    @PostMapping("/folders")
    @Operation(summary = "Create a folder")
    public ResponseEntity<ResourceItemResponse> createFolder(@Valid @RequestBody CreateFolderRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(resourceService.createFolder(request));
    }

    @PostMapping(path = "/files", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload a file")
    public ResponseEntity<ResourceItemResponse> uploadFile(@RequestParam Long ownerId,
                                                             @RequestParam(required = false) Long parentId,
                                                             @RequestParam("file") MultipartFile file) {
        return ResponseEntity.status(HttpStatus.CREATED).body(resourceService.uploadFile(ownerId, parentId, file));
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Rename a file or folder")
    public ResponseEntity<ResourceItemResponse> rename(@RequestParam Long ownerId, @PathVariable Long id,
                                                         @Valid @RequestBody RenameResourceRequest request) {
        return ResponseEntity.ok(resourceService.rename(ownerId, id, request.name()));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a file, or a folder and everything inside it")
    public ResponseEntity<Void> delete(@RequestParam Long ownerId, @PathVariable Long id) {
        resourceService.delete(ownerId, id);
        return ResponseEntity.noContent().build();
    }
}
