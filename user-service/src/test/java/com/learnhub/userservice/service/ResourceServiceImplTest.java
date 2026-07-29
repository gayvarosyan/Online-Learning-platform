package com.learnhub.userservice.service;

import com.learnhub.userservice.dto.CreateFolderRequest;
import com.learnhub.userservice.dto.PageResponse;
import com.learnhub.userservice.dto.ResourceItemResponse;
import com.learnhub.userservice.entity.InstructorFile;
import com.learnhub.userservice.entity.ResourceItemType;
import com.learnhub.userservice.exception.InvalidResourceOperationException;
import com.learnhub.userservice.exception.ResourceNotFoundException;
import com.learnhub.userservice.repository.InstructorFileRepository;
import com.learnhub.userservice.service.impl.ResourceServiceImpl;
import com.learnhub.userservice.storage.StorageService;
import com.learnhub.userservice.validation.ResourceFileValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ResourceServiceImplTest {

    @Mock
    private InstructorFileRepository repository;

    @Mock
    private StorageService storageService;

    @Mock
    private ResourceFileValidator resourceFileValidator;

    @Mock
    private ResourceResponseFactory responseFactory;

    @InjectMocks
    private ResourceServiceImpl resourceService;

    private InstructorFile folder;
    private InstructorFile file;
    private ResourceItemResponse response;

    @BeforeEach
    void setUp() {
        folder = InstructorFile.builder()
                .id(1L).ownerId(10L).parentId(null).name("Lectures")
                .itemType(ResourceItemType.FOLDER).createdAt(Instant.now()).updatedAt(Instant.now())
                .build();
        file = InstructorFile.builder()
                .id(2L).ownerId(10L).parentId(1L).name("slides.pdf")
                .itemType(ResourceItemType.FILE).storageKey("instructor-resources/10/abc.pdf")
                .contentType("application/pdf").sizeBytes(1024L)
                .createdAt(Instant.now()).updatedAt(Instant.now())
                .build();
        response = new ResourceItemResponse(2L, 10L, 1L, "slides.pdf", ResourceItemType.FILE,
                "application/pdf", 1024L, "https://signed-url", Instant.now(), Instant.now());
    }

    @Test
    void list_returnsPagedResults() {
        Pageable pageable = PageRequest.of(0, 20);
        when(repository.findAll(ArgumentMatchers.<Specification<InstructorFile>>any(), eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(file), pageable, 1));
        when(responseFactory.create(file)).thenReturn(response);

        PageResponse<ResourceItemResponse> result = resourceService.list(10L, 1L, null, pageable);

        assertThat(result.content()).containsExactly(response);
        assertThat(result.totalElements()).isEqualTo(1);
    }

    @Test
    void createFolder_savesRootFolderWhenNoParent() {
        CreateFolderRequest request = new CreateFolderRequest(10L, null, "New Folder");
        when(repository.save(any(InstructorFile.class))).thenReturn(folder);
        when(responseFactory.create(folder)).thenReturn(response);

        ResourceItemResponse result = resourceService.createFolder(request);

        assertThat(result).isEqualTo(response);
        verify(repository, never()).findById(any());
    }

    @Test
    void createFolder_throwsWhenParentIsAFile() {
        CreateFolderRequest request = new CreateFolderRequest(10L, 2L, "New Folder");
        when(repository.findById(2L)).thenReturn(Optional.of(file));

        assertThatThrownBy(() -> resourceService.createFolder(request))
                .isInstanceOf(InvalidResourceOperationException.class);

        verify(repository, never()).save(any());
    }

    @Test
    void createFolder_throwsWhenParentMissing() {
        CreateFolderRequest request = new CreateFolderRequest(10L, 99L, "New Folder");
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> resourceService.createFolder(request))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void uploadFile_validatesAndStoresUnderOwnerPrefix() {
        MultipartFile multipartFile = new MockMultipartFile("file", "slides.pdf", "application/pdf", "pdf-bytes".getBytes());
        when(repository.findById(1L)).thenReturn(Optional.of(folder));
        when(storageService.upload(eq(multipartFile), eq("instructor-resources/10"))).thenReturn("instructor-resources/10/xyz.pdf");
        when(repository.save(any(InstructorFile.class))).thenReturn(file);
        when(responseFactory.create(file)).thenReturn(response);

        ResourceItemResponse result = resourceService.uploadFile(10L, 1L, multipartFile);

        assertThat(result).isEqualTo(response);
        verify(resourceFileValidator).validate(multipartFile);
    }

    @Test
    void rename_updatesNameAndTrimsWhitespace() {
        when(repository.findById(1L)).thenReturn(Optional.of(folder));
        when(repository.save(folder)).thenReturn(folder);
        when(responseFactory.create(folder)).thenReturn(response);

        resourceService.rename(10L, 1L, "  Renamed  ");

        assertThat(folder.getName()).isEqualTo("Renamed");
    }

    @Test
    void rename_throwsWhenCallerIsNotTheOwner() {
        when(repository.findById(1L)).thenReturn(Optional.of(folder));

        assertThatThrownBy(() -> resourceService.rename(99L, 1L, "Renamed"))
                .isInstanceOf(InvalidResourceOperationException.class);

        verify(repository, never()).save(any());
    }

    @Test
    void delete_removesFileAndDeletesFromStorage() {
        when(repository.findById(2L)).thenReturn(Optional.of(file));

        resourceService.delete(10L, 2L);

        verify(storageService).delete("instructor-resources/10/abc.pdf");
        verify(repository).delete(file);
    }

    @Test
    void delete_throwsWhenCallerIsNotTheOwner() {
        when(repository.findById(2L)).thenReturn(Optional.of(file));

        assertThatThrownBy(() -> resourceService.delete(99L, 2L))
                .isInstanceOf(InvalidResourceOperationException.class);

        verify(repository, never()).delete(any(InstructorFile.class));
    }

    @Test
    void delete_recursivelyDeletesFolderContents() {
        InstructorFile nestedFile = InstructorFile.builder()
                .id(3L).ownerId(10L).parentId(1L).name("notes.pdf")
                .itemType(ResourceItemType.FILE).storageKey("instructor-resources/10/notes.pdf")
                .build();
        when(repository.findById(1L)).thenReturn(Optional.of(folder));
        when(repository.findByParentId(1L)).thenReturn(List.of(nestedFile));

        resourceService.delete(10L, 1L);

        verify(storageService).delete("instructor-resources/10/notes.pdf");
        verify(repository).delete(nestedFile);
        verify(repository).delete(folder);
    }

    @Test
    void delete_throwsWhenMissing() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> resourceService.delete(10L, 99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
