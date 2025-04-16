package com.epam.resourceservice.contracttest;

import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import com.epam.resourceservice.ResourceServiceApplication;
import com.epam.resourceservice.controller.ResourceServiceController;
import com.epam.resourceservice.service.ResourceServiceImpl;

import io.restassured.module.mockmvc.RestAssuredMockMvc;

import org.springframework.beans.factory.annotation.Autowired;

@SpringBootTest(classes=ResourceServiceApplication.class)
public abstract class BaseContractTest {

	@Autowired
	private ResourceServiceController resourceController;
	
    @MockBean
    private ResourceServiceImpl resourceService;
    
    @BeforeEach
    public void setup() throws IOException {
        RestAssuredMockMvc.standaloneSetup(resourceController);
        Path mp3FilePath = Path.of("src/test/resources/test.mp3");

        // Read the file content into a byte array
        byte[] mockFileContent = Files.readAllBytes(mp3FilePath);

        ResponseEntity<ByteArrayResource> mockResponse = ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .contentLength(mockFileContent.length)
                .header("Content-Disposition", "attachment; filename=test.mp3")
                .body(new ByteArrayResource(mockFileContent));
        
        when(resourceService.getResource("1")).thenReturn(mockResponse);
    }
}