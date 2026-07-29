package com.learnhub.userservice.service;

import com.learnhub.userservice.dto.CreateFolderRequest;
import com.learnhub.userservice.dto.PageResponse;
import com.learnhub.userservice.dto.ResourceItemResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

public interface ResourceService {

    PageResponse<ResourceItemResponse> list(Long ownerId, Long parentId, String search, Pageable pageable);

    ResourceItemResponse createFolder(CreateFolderRequest request);

    ResourceItemResponse uploadFile(Long ownerId, Long parentId, MultipartFile file);

    ResourceItemResponse rename(Long ownerId, Long id, String name);

    void delete(Long ownerId, Long id);
}
