package com.learnhub.userservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.learnhub.userservice.dto.CreateFolderRequest;
import com.learnhub.userservice.dto.PageResponse;
import com.learnhub.userservice.dto.ResourceItemResponse;
import com.learnhub.userservice.entity.ResourceItemType;
import com.learnhub.userservice.exception.InvalidResourceOperationException;
import com.learnhub.userservice.security.SecurityConfig;
import com.learnhub.userservice.service.ResourceService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ResourceController.class)
@Import(SecurityConfig.class)
class ResourceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ResourceService resourceService;

    @Test
    void list_returns200WithPagedBody() throws Exception {
        ResourceItemResponse item = new ResourceItemResponse(1L, 10L, null, "Lectures", ResourceItemType.FOLDER,
                null, null, null, Instant.now(), Instant.now());
        PageResponse<ResourceItemResponse> page = new PageResponse<>(List.of(item), 0, 20, 1, 1);
        when(resourceService.list(eq(10L), eq(null), eq(null), any(Pageable.class))).thenReturn(page);

        mockMvc.perform(get("/api/resources").param("ownerId", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Lectures"));
    }

    @Test
    void createFolder_returns201() throws Exception {
        CreateFolderRequest request = new CreateFolderRequest(10L, null, "Lectures");
        ResourceItemResponse response = new ResourceItemResponse(1L, 10L, null, "Lectures", ResourceItemType.FOLDER,
                null, null, null, Instant.now(), Instant.now());
        when(resourceService.createFolder(any())).thenReturn(response);

        mockMvc.perform(post("/api/resources/folders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.itemType").value("FOLDER"));
    }

    @Test
    void createFolder_returns400OnBlankName() throws Exception {
        CreateFolderRequest request = new CreateFolderRequest(10L, null, "");

        mockMvc.perform(post("/api/resources/folders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void uploadFile_returns201() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "notes.pdf", "application/pdf", "bytes".getBytes());
        ResourceItemResponse response = new ResourceItemResponse(2L, 10L, null, "notes.pdf", ResourceItemType.FILE,
                "application/pdf", 5L, "https://signed-url", Instant.now(), Instant.now());
        when(resourceService.uploadFile(eq(10L), eq(null), any())).thenReturn(response);

        mockMvc.perform(multipart("/api/resources/files").file(file).param("ownerId", "10"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.downloadUrl").value("https://signed-url"));
    }

    @Test
    void createFolder_returns400WhenParentNotAFolder() throws Exception {
        CreateFolderRequest request = new CreateFolderRequest(10L, 2L, "Lectures");
        when(resourceService.createFolder(any())).thenThrow(new InvalidResourceOperationException("Target parent is not a folder"));

        mockMvc.perform(post("/api/resources/folders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rename_returns200() throws Exception {
        ResourceItemResponse response = new ResourceItemResponse(1L, 10L, null, "Renamed", ResourceItemType.FOLDER,
                null, null, null, Instant.now(), Instant.now());
        when(resourceService.rename(eq(10L), eq(1L), eq("Renamed"))).thenReturn(response);

        mockMvc.perform(patch("/api/resources/1")
                        .param("ownerId", "10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Renamed\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Renamed"));
    }

    @Test
    void delete_returns204() throws Exception {
        mockMvc.perform(delete("/api/resources/1").param("ownerId", "10"))
                .andExpect(status().isNoContent());
    }
}
