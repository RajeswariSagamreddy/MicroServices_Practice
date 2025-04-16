package com.epam.test.contract;

import com.epam.resourceprocessor.ResourceProcessorApplication;
import com.epam.resourceprocessor.dto.SongMetaDataDTO;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.contract.stubrunner.spring.AutoConfigureStubRunner;
import org.springframework.cloud.contract.stubrunner.spring.StubRunnerProperties;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.TestPropertySource;
import org.springframework.web.client.RestTemplate;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@SpringBootTest(classes = ResourceProcessorApplication.class, webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureStubRunner(ids = {
		"com.epam:resource-service:+:stubs:6565",
		"com.epam:song-service:+:stubs:6566"
},
stubsMode = StubRunnerProperties.StubsMode.LOCAL)
@TestPropertySource(properties = { "eureka.client.enabled=false", "eureka.client.register-with-eureka=false",
		"eureka.client.fetch-registry=false" })
public class ResourceProcessorServiceContractTest {

	@Autowired
	private RestTemplate restTemplate;

	@Test
	public void testGetResource() throws IOException {
		ResponseEntity<ByteArrayResource> response = restTemplate.getForEntity("http://localhost:6565/resources/1",
				ByteArrayResource.class);

		assertEquals("application/octet-stream", response.getHeaders().getContentType().toString());
		assertEquals("attachment; filename=test.mp3", response.getHeaders().getFirst("Content-Disposition"));
		assertEquals("189815", response.getHeaders().getFirst("Content-Length"));
	}
	
	@Test
	public void testUploadSongDetails() {
		SongMetaDataDTO mockRequest = new SongMetaDataDTO();
		mockRequest.setId(1);
		mockRequest.setName("test song");
		mockRequest.setAlbum("test album");
		mockRequest.setArtist("test artist");
        mockRequest.setYear("2024");
        mockRequest.setDuration("03:45");
		ResponseEntity<Map<String, Integer>> response = restTemplate.exchange("http://localhost:6566/songs",
				HttpMethod.POST,
				new HttpEntity<>(mockRequest),
				new ParameterizedTypeReference<Map<String,Integer>>() {}
		);

		assertNotNull(response);
		assertEquals(200, response.getStatusCodeValue());
		assertEquals(1, response.getBody().get("id"));
	}
	
	@Test
	public void testDeleteSongData() {
		ResponseEntity<Map<String, List<Integer>>> response = restTemplate.exchange(
				"http://localhost:6566/songs/1,2,3",
	            HttpMethod.DELETE,
	            null,
	            new ParameterizedTypeReference<Map<String, List<Integer>>>() {}
	        );

		assertNotNull(response);
		assertEquals(200, response.getStatusCodeValue());
		assertEquals(List.of(1,2,3), response.getBody().get("ids"));
	}
}
