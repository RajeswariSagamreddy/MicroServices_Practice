package com.epam.resourceservice.service;

import java.io.File;
import java.io.IOException;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.epam.resourceservice.dto.StorageTypeDTO;
import com.epam.resourceservice.entity.ResourceEntity;
import com.epam.resourceservice.exceptions.BadRequestException;
import com.epam.resourceservice.exceptions.ResourceNotFoundException;
import com.epam.resourceservice.repository.ResourceServiceRepo;
import com.epam.resourceservice.util.ResourceServiceUtil;

import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

@Service
public class ResourceServiceImpl {

	@Value("${resource.exchange.name}")
	private String exchangeName;

	@Value("${storage.service.url}")
	private String storageServiceUrl;

	@Autowired
	private ResourceServiceRepo resourceServiceRepo;

	@Autowired
	private S3Client s3Client;

	@Autowired
	private RabbitTemplate rabbitTemplate;

	@Autowired
	private StorageServiceClient storageClient;
	
	public Integer uploadResource(MultipartFile file) {

		try {
			if (null != file && !ResourceServiceUtil.validateInputFile(file.getBytes()))
				throw new BadRequestException("The request body is invalid MP3");

			File convertedFile = new File(System.getProperty("java.io.tmpdir") + "/" + file.getOriginalFilename());
			file.transferTo(convertedFile);

			ResourceEntity resource = processFileStorage(file, convertedFile, "staging", null);
			
			String response = (String) rabbitTemplate.convertSendAndReceive(exchangeName, "resourceService.resourceId" , resource.getId());

			if(null != response && response.equalsIgnoreCase("success")) {
				processFileStorage(file, convertedFile, "permanent", resource.getId());
				return resource.getId();
			}
			else
				throw new RuntimeException("No response received from resource processor");

		} catch (IOException ex) {
			throw new RuntimeException("Invalid file", ex);
		}
	}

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
		resource.setId(resourceId);//set id for staging and permanent to differentiate

		return resourceServiceRepo.save(resource);
	}


	public String uploadFileToS3Bucket(String fileName, File file, String bucketName, String uploadedPath) {

		PutObjectRequest putObjectRequest = PutObjectRequest.builder().bucket(bucketName).key(fileName).build();

		s3Client.putObject(putObjectRequest, Paths.get(file.getPath()));

		return uploadedPath + fileName;
	}

	public ResponseEntity<ByteArrayResource> getResource(String id) {

		try {
			int resourceId = Integer.parseInt(id);
			if (!ResourceServiceUtil.validateResourceId(resourceId))
				throw new BadRequestException(
						"The provided ID is invalid (e.g., contains letters, decimals, is negative, or zero).");

			ResourceEntity resource = resourceServiceRepo.findById(resourceId)
					.orElseThrow(() -> new ResourceNotFoundException("Resource with the specified ID does not exist"));
			
			List<StorageTypeDTO> bucketDetails = storageClient.getStorageDetails();

			StorageTypeDTO filteredObj = bucketDetails.stream()
			        .filter(obj -> obj.getStorageType().equalsIgnoreCase(resource.getFileState()))
			        .findFirst()
			        .orElseThrow(() -> new ResourceNotFoundException("No matching bucket found for storageType: " + resource.getFileState()));
			
			GetObjectRequest request = GetObjectRequest.builder().bucket(filteredObj.getBucket()).key(resource.getFileName())
					.build();

			ResponseBytes<?> objectBytes = s3Client.getObjectAsBytes(request);

			return ResponseEntity.ok().contentType(MediaType.valueOf("audio/mpeg")) // For MP3 files
					.contentLength(objectBytes.asByteArray().length)
					.header("Content-Disposition", "attachment; filename=audio.mp3")
					.body(new ByteArrayResource(objectBytes.asByteArray()));

		} catch (NumberFormatException e) {
			throw new BadRequestException(
					"The provided ID is invalid (e.g., contains letters, decimals, is negative, or zero).");
		}
	}

	public List<Integer> deleteResources(String idList) {

		if (!ResourceServiceUtil.validateIdList(idList))
			throw new BadRequestException("CSV string format is invalid or exceeds length restrictions.");

		List<Integer> deletedIds = new ArrayList<>();
		String[] idsArray = idList.split(",");

		for (String idStr : idsArray) {
			Integer id = Integer.parseInt(idStr);
			if (resourceServiceRepo.existsById(id)) {
				resourceServiceRepo.deleteById(id);
				deletedIds.add(id);
			}
		}
		if (deletedIds.size() > 0)
			rabbitTemplate.convertAndSend(exchangeName, "resourceService.resourceIdList", deletedIds);
//			deleteSongMetadata(deletedIds);

		return deletedIds;
	}

}
