package com.epam.unit.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.io.File;
import java.util.List;

import com.epam.resourceservice.dto.StorageTypeDTO;
import com.epam.resourceservice.entity.ResourceEntity;
import com.epam.resourceservice.exceptions.ResourceNotFoundException;
import com.epam.resourceservice.repository.ResourceServiceRepo;
import com.epam.resourceservice.service.StorageHandlerService;
import com.epam.resourceservice.service.StorageServiceClient;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

public class StorageHandlerServiceTest {

    @InjectMocks
    private StorageHandlerService storageHandlerService;

    @Mock
    private ResourceServiceRepo resourceServiceRepo;

    @Mock
    private StorageServiceClient storageClient;

    @Mock
    private S3Client s3Client;

    @BeforeEach
    public void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    public void testProcessFileStorage_ValidStagingUpload() throws Exception {
        String fileName = "test.mp3";
        String storageType = "staging";
        String bucket = "test-bucket";
        String path = "audio/";

        StorageTypeDTO storageTypeDTO = new StorageTypeDTO(1, storageType, bucket, path);
        when(storageClient.getStorageDetails()).thenReturn(List.of(storageTypeDTO));

        MultipartFile multipartFile = new MockMultipartFile("file", fileName, "audio/mpeg", "test content".getBytes());
        File convertedFile = File.createTempFile("test", ".mp3");

        ResourceEntity mockSavedEntity = new ResourceEntity();
        mockSavedEntity.setId(1);
        when(resourceServiceRepo.saveAndFlush(any(ResourceEntity.class))).thenReturn(mockSavedEntity);

        ResourceEntity result = storageHandlerService.processFileStorage(multipartFile, convertedFile, storageType, null);

        assertNotNull(result);
        assertEquals(1, result.getId());

        verify(storageClient, times(1)).getStorageDetails();
        verify(s3Client, times(1)).putObject(any(PutObjectRequest.class), eq(convertedFile.toPath()));
        verify(resourceServiceRepo, times(1)).saveAndFlush(any(ResourceEntity.class));
    }

    @Test
    public void testProcessFileStorage_InvalidStorageType_ThrowsException() throws Exception {
        when(storageClient.getStorageDetails()).thenReturn(List.of(
                new StorageTypeDTO(1, "permanent", "perm-bucket", "perm-path/")
        ));

        MultipartFile multipartFile = new MockMultipartFile("file", "test.mp3", "audio/mpeg", "test content".getBytes());
        File convertedFile = File.createTempFile("test", ".mp3");

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class, () -> {
            storageHandlerService.processFileStorage(multipartFile, convertedFile, "staging", null);
        });

        assertTrue(exception.getMessage().contains("No matching bucket found for storageType"));
        verify(storageClient, times(1)).getStorageDetails();
        verifyNoInteractions(resourceServiceRepo);
        verify(s3Client, never()).putObject(any(PutObjectRequest.class), eq(convertedFile.toPath()));
    }
}
