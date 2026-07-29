package com.learnhub.userservice.service.impl;

import com.learnhub.userservice.dto.CreateFolderRequest;
import com.learnhub.userservice.dto.PageResponse;
import com.learnhub.userservice.dto.ResourceItemResponse;
import com.learnhub.userservice.entity.InstructorFile;
import com.learnhub.userservice.entity.ResourceItemType;
import com.learnhub.userservice.exception.InvalidResourceOperationException;
import com.learnhub.userservice.exception.ResourceNotFoundException;
import com.learnhub.userservice.repository.InstructorFileRepository;
import com.learnhub.userservice.repository.InstructorFileSpecifications;
import com.learnhub.userservice.service.ResourceResponseFactory;
import com.learnhub.userservice.service.ResourceService;
import com.learnhub.userservice.storage.StorageService;
import com.learnhub.userservice.validation.ResourceFileValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ResourceServiceImpl implements ResourceService {

    private static final String RESOURCE_KEY_PREFIX = "instructor-resources";

    private final InstructorFileRepository repository;
    private final StorageService storageService;
    private final ResourceFileValidator resourceFileValidator;
    private final ResourceResponseFactory responseFactory;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ResourceItemResponse> list(Long ownerId, Long parentId, String search, Pageable pageable) {
        Page<ResourceItemResponse> page = repository
                .findAll(InstructorFileSpecifications.matching(ownerId, parentId, search), pageable)
                .map(responseFactory::create);
        return PageResponse.from(page);
    }

    @Override
    @Transactional
    public ResourceItemResponse createFolder(CreateFolderRequest request) {
        validateParentIsFolder(request.ownerId(), request.parentId());

        InstructorFile folder = InstructorFile.builder()
                .ownerId(request.ownerId())
                .parentId(request.parentId())
                .name(request.name().trim())
                .itemType(ResourceItemType.FOLDER)
                .build();
        InstructorFile saved = repository.save(folder);
        log.info("Created folder id={} for owner={}", saved.getId(), saved.getOwnerId());
        return responseFactory.create(saved);
    }

    @Override
    @Transactional
    public ResourceItemResponse uploadFile(Long ownerId, Long parentId, MultipartFile file) {
        resourceFileValidator.validate(file);
        validateParentIsFolder(ownerId, parentId);

        String key = storageService.upload(file, RESOURCE_KEY_PREFIX + "/" + ownerId);
        InstructorFile item = InstructorFile.builder()
                .ownerId(ownerId)
                .parentId(parentId)
                .name(file.getOriginalFilename())
                .itemType(ResourceItemType.FILE)
                .storageKey(key)
                .contentType(file.getContentType())
                .sizeBytes(file.getSize())
                .build();
        InstructorFile saved = repository.save(item);
        log.info("Uploaded resource file id={} for owner={}", saved.getId(), saved.getOwnerId());
        return responseFactory.create(saved);
    }

    @Override
    @Transactional
    public ResourceItemResponse rename(Long ownerId, Long id, String name) {
        InstructorFile item = findOwnedOrThrow(ownerId, id);
        item.setName(name.trim());
        InstructorFile saved = repository.save(item);
        log.info("Renamed resource id={} for owner={}", id, ownerId);
        return responseFactory.create(saved);
    }

    @Override
    @Transactional
    public void delete(Long ownerId, Long id) {
        InstructorFile item = findOwnedOrThrow(ownerId, id);
        deleteRecursively(item);
        log.info("Deleted resource id={} for owner={}", id, ownerId);
    }

    private void deleteRecursively(InstructorFile item) {
        if (item.getItemType() == ResourceItemType.FOLDER) {
            List<InstructorFile> children = repository.findByParentId(item.getId());
            children.forEach(this::deleteRecursively);
        } else {
            storageService.delete(item.getStorageKey());
        }
        repository.delete(item);
    }

    private void validateParentIsFolder(Long ownerId, Long parentId) {
        if (parentId == null) {
            return;
        }
        InstructorFile parent = findOwnedOrThrow(ownerId, parentId);
        if (parent.getItemType() != ResourceItemType.FOLDER) {
            throw new InvalidResourceOperationException("Target parent is not a folder");
        }
    }

    private InstructorFile findOrThrow(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Resource not found with id: " + id));
    }

    private InstructorFile findOwnedOrThrow(Long ownerId, Long id) {
        InstructorFile item = findOrThrow(id);
        if (!item.getOwnerId().equals(ownerId)) {
            throw new InvalidResourceOperationException("Resource " + id + " does not belong to owner " + ownerId);
        }
        return item;
    }
}
