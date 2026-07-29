package com.learnhub.courseservice.storage;

import org.springframework.web.multipart.MultipartFile;

public interface StorageService {

    String upload(MultipartFile file, String keyPrefix);

    void delete(String key);

    String getUrl(String key);
}
