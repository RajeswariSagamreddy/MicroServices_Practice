package com.epam.resourceservice.service;

import java.io.File;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.epam.resourceservice.dto.StorageTypeDTO;
import com.epam.resourceservice.entity.ResourceEntity;
import com.epam.resourceservice.exceptions.ResourceNotFoundException;
import com.epam.resourceservice.repository.ResourceServiceRepo;

import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

@Service
public class StorageHandlerService {

    @Autowired
    private ResourceServiceRepo resourceServiceRepo;

    @Autowired
    private StorageServiceClient storageClient;

    @Autowired
    private S3Client s3Client;

    @Transactional
    public ResourceEntity processFileStorage(MultipartFile file, File convertedFile, String storageType, Integer resourceId) {
        List<StorageTypeDTO> bucketDetails = storageClient.getStorageDetails();

        StorageTypeDTO filteredObj = bucketDetails.stream()
            .filter(obj -> obj.getStorageType().equalsIgnoreCase(storageType))
            .findFirst()
            .orElseThrow(() -> new ResourceNotFoundException("No matching bucket found for storageType: " + storageType));

        String stagingFilePathUrl = uploadFileToS3Bucket(file.getOriginalFilename(), convertedFile,
                filteredObj.getBucket(), filteredObj.getPath());

        ResourceEntity resource = new ResourceEntity();
        resource.setFileName(file.getOriginalFilename());
        resource.setFilePath(stagingFilePathUrl);
        resource.setFileState(storageType);
        resource.setId(resourceId);

        return resourceServiceRepo.saveAndFlush(resource);
    }

    private String uploadFileToS3Bucket(String fileName, File file, String bucketName, String uploadedPath) {
        PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                .bucket(bucketName)
                .key(fileName)
                .build();

        s3Client.putObject(putObjectRequest, file.toPath());
        return uploadedPath + fileName;
    }
}
