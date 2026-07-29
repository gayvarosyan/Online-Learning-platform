package com.learnhub.userservice.storage;

import com.learnhub.userservice.config.S3Properties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class S3StorageServiceTest {

    @Mock
    private S3Client s3Client;

    @Mock
    private S3Presigner s3Presigner;

    private S3StorageService storageService;

    @BeforeEach
    void setUp() {
        S3Properties properties = new S3Properties();
        properties.setBucket("test-bucket");
        storageService = new S3StorageService(s3Client, s3Presigner, properties);
    }

    @Test
    void upload_keepsSafeExtension() {
        MockMultipartFile file = new MockMultipartFile("file", "photo.jpg", "image/jpeg", "bytes".getBytes());
        when(s3Client.putObject(any(PutObjectRequest.class), any(RequestBody.class))).thenReturn(null);

        String key = storageService.upload(file, "profile-pictures/1");

        assertThat(key).endsWith(".jpg");
    }

    @Test
    void upload_stripsUnsafeExtensionCharacters() {
        MockMultipartFile file = new MockMultipartFile("file", "evil../../../etc/passwd.sh; rm -rf", "text/plain", "bytes".getBytes());
        when(s3Client.putObject(any(PutObjectRequest.class), any(RequestBody.class))).thenReturn(null);

        String key = storageService.upload(file, "profile-pictures/1");

        assertThat(key).doesNotContain(" ").doesNotContain(";").doesNotContain("/etc");
    }
}
