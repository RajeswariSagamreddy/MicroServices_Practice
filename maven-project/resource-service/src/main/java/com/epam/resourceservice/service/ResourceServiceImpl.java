package com.epam.resourceservice.service;

import java.io.File;
import java.io.IOException;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.epam.resourceservice.entity.ResourceEntity;
import com.epam.resourceservice.exceptions.BadRequestException;
import com.epam.resourceservice.exceptions.ResourceNotFoundException;
import com.epam.resourceservice.repository.ResourceServiceRepo;
import com.epam.resourceservice.util.ResourceServiceUtil;

import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.Bucket;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

@Service
public class ResourceServiceImpl {

	@Value("${config.aws.s3.bucket-name}")
	private String bucketName;

	@Value("${config.aws.s3.url}")
	private String s3EndpointUrl;
	
	@Value("${resource.exchange.name}")
    private String exchangeName;

	@Autowired
	private ResourceServiceRepo resourceServiceRepo;

	@Autowired
	private S3Client s3Client;
	
	@Autowired
	private RabbitTemplate rabbitTemplate;
	
	public Integer uploadResource(MultipartFile file) {

		try {
			if (null != file && !ResourceServiceUtil.validateInputFile(file.getBytes()))
				throw new BadRequestException("The request body is invalid MP3");
			
			File convertedFile = new File(System.getProperty("java.io.tmpdir") + "/" + file.getOriginalFilename());
	        file.transferTo(convertedFile);
	        
			createBucketIfNotExists();
			String uploadedFilePathUrl = uploadFileToS3Bucket(file.getOriginalFilename(),convertedFile);

			ResourceEntity resource = new ResourceEntity();
			resource.setFileName(file.getOriginalFilename());
			resource.setFilePath(uploadedFilePathUrl);

			resource = resourceServiceRepo.save(resource);
			
			rabbitTemplate.convertAndSend(exchangeName, "reourceService.resourceId",
	                resource.getId());

			return resource.getId();

		} catch (IOException ex) {
			throw new RuntimeException("Invalid file", ex);
		}
	}

	private void createBucketIfNotExists() {
		
		List<Bucket> buckets = s3Client.listBuckets().buckets();

        // Check if the bucket already exists
        boolean bucketExists = buckets.stream()
                .anyMatch(bucket -> bucket.name().equals(bucketName));

        if (!bucketExists) {
            // Create the bucket if it doesn't exist
            CreateBucketRequest createBucketRequest = CreateBucketRequest.builder()
                    .bucket(bucketName)
                    .build();

            s3Client.createBucket(createBucketRequest);
        }
    }
	
	private String uploadFileToS3Bucket(String fileName, File file) {
		
		PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                .bucket(bucketName)
                .key(fileName)
                .build();

        s3Client.putObject(putObjectRequest, Paths.get(file.getPath()));
		
		return s3EndpointUrl + "/" + bucketName + "/" + fileName;
	}

	public ResponseEntity<ByteArrayResource> getResource(String id) {

		try {
			int resourceId = Integer.parseInt(id);
			if (!ResourceServiceUtil.validateResourceId(resourceId))
				throw new BadRequestException(
						"The provided ID is invalid (e.g., contains letters, decimals, is negative, or zero).");

			if (!resourceServiceRepo.existsById(resourceId))
				throw new ResourceNotFoundException("Resource with the specified ID does not exist");

			ResourceEntity resource = resourceServiceRepo.findById(resourceId)
					.orElseThrow(() -> new ResourceNotFoundException("Resource not found"));

			GetObjectRequest request = GetObjectRequest.builder().bucket(bucketName).key(resource.getFileName())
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
			rabbitTemplate.convertAndSend(exchangeName, "reourceService.resourceIdList",
	                deletedIds);
//			deleteSongMetadata(deletedIds);

		return deletedIds;
	}

}
