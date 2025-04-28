package com.epam.storageservice.s3config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.epam.storageservice.entity.StorageEntity;
import com.epam.storageservice.entity.StorageType;
import com.epam.storageservice.repository.StorageServiceRepository;

import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;

@Configuration
public class Initializer {

	@Value("${config.aws.s3.staging-bucket}")
	private String stagingBucket;

	@Value("${config.aws.s3.permanent-bucket}")
	private String permanentBucket;
	
	@Value("${config.aws.s3.url}")
	private String s3url;

	private final StorageServiceRepository storageRepository;
	
    private final S3Client s3Client;

    public Initializer(StorageServiceRepository storageRepository, S3Client s3Client) {
        this.storageRepository = storageRepository;
        this.s3Client = s3Client;
    }
    
	@Bean
	CommandLineRunner createBuckets() {
		return args -> {
			
			//database initialization
			if (!storageRepository.existsByStorageType(StorageType.STAGING.getValue())) {
				StorageEntity staging = new StorageEntity();
                staging.setStorageType(StorageType.STAGING.getValue());
                staging.setBucket(stagingBucket);
                staging.setPath(s3url + "/" + stagingBucket + "/");
                storageRepository.save(staging);
            }

            if (!storageRepository.existsByStorageType(StorageType.PERMANENT.getValue())) {
            	StorageEntity permanent = new StorageEntity();
                permanent.setStorageType(StorageType.PERMANENT.getValue());
                permanent.setBucket(permanentBucket);
                permanent.setPath(s3url + "/" + permanentBucket + "/");
                storageRepository.save(permanent);
            }
            
            //bucket initialization
			if (!bucketExists(s3Client, stagingBucket)) {
				s3Client.createBucket(CreateBucketRequest.builder().bucket(stagingBucket).build());
			}

			if (!bucketExists(s3Client, permanentBucket)) {
				s3Client.createBucket(CreateBucketRequest.builder().bucket(permanentBucket).build());
			}
		};
	}

	private boolean bucketExists(S3Client s3Client, String bucketName) {
		try {
			return s3Client.listBuckets().buckets().stream().anyMatch(b -> b.name().equals(bucketName));
		} catch (Exception e) {
			return false;
		}
	}

}