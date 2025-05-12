package com.epam.resourceservice.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import com.epam.resourceservice.dto.StorageTypeDTO;
import com.epam.resourceservice.exceptions.ResourceNotFoundException;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;

@Service
public class StorageServiceClient {

	@Value("${storage.service.url}")
	private String STORAGE_SERVICE_URL;
	
	@Value("${config.aws.s3.url}")
	private String s3Url;
	
	@Autowired
	private RestTemplate restTemplate;
	
	@Autowired
	private OAuth2AuthorizedClientManager authorizedClientManager;

	@CircuitBreaker(name = "storageService", fallbackMethod = "getStorageDetailsFallback")
	public List<StorageTypeDTO> getStorageDetails() {

		OAuth2AuthorizeRequest authorizeRequest = OAuth2AuthorizeRequest.withClientRegistrationId("resource-service-client")
                .principal("resource-service")
                .build();

        OAuth2AuthorizedClient authorizedClient = authorizedClientManager.authorize(authorizeRequest);
        
        if (authorizedClient == null) {
            throw new IllegalStateException("Failed to authorize client");
        }

		HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(authorizedClient.getAccessToken().getTokenValue());
        
	    HttpEntity<?> entity = new HttpEntity<>(headers);
	    
		ResponseEntity<List<StorageTypeDTO>> responseEntity =
	            restTemplate.exchange(
	            		STORAGE_SERVICE_URL, 
	                    HttpMethod.GET, 
	                    entity, 
	                    new ParameterizedTypeReference<List<StorageTypeDTO>>() {}
	            );

	    List<StorageTypeDTO> bucketDetails = responseEntity.getBody();

	    if (bucketDetails == null || bucketDetails.isEmpty()) {
	        throw new ResourceNotFoundException("No bucket details found");
	    }

	    return bucketDetails;
	}

	public List<StorageTypeDTO> getStorageDetailsFallback(Throwable t) {

		StorageTypeDTO stub1 = new StorageTypeDTO(1, "STAGING", "staging-bucket", s3Url + "/staging-bucket/");
		StorageTypeDTO stub2 = new StorageTypeDTO(2, "PERMANENT", "permanent-bucket", s3Url + "/permanent-bucket/");

	    return List.of(stub1, stub2);
	}
}
