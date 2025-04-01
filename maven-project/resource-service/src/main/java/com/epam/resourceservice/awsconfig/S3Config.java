package com.epam.resourceservice.awsconfig;

import java.net.URI;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3ClientBuilder;
import software.amazon.awssdk.services.s3.S3Configuration;

@Configuration
public class S3Config {

	@Value("${config.aws.region}")
	private String region;

	@Value("${config.aws.s3.url}")
	private String s3EndpointUrl;

	@Value("${config.aws.s3.bucket-name}")
	private String bucketName;

	@Value("${config.aws.s3.access-key}")
	private String accessKey;

	@Value("${config.aws.s3.secret-key}")
	private String secretKey;

	@Bean
	public S3Client s3Client() {
		S3ClientBuilder s3ClientBuilder = S3Client.builder();

		s3ClientBuilder.region(Region.of(region)) // Default region used in LocalStack
				.credentialsProvider(
						StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKey, secretKey) // Dummy
																												// credentials
						)).endpointOverride(URI.create(s3EndpointUrl)) // LocalStack endpoint for S3
				.serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true) // Enables path-style
																								// access for LocalStack
																								// compatibility
						.build());

		return s3ClientBuilder.build();
	}
}
