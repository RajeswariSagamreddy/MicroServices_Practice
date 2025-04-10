package com.epam.unit.controller;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import com.epam.resourceservice.controller.ResourceServiceController;
import com.epam.resourceservice.service.ResourceServiceImpl;

@ExtendWith(SpringExtension.class)
@AutoConfigureMockMvc
public class ResourceServiceControllerTest {

	@InjectMocks
    ResourceServiceController resourceServiceController;

    @Mock
    ResourceServiceImpl resourceServiceImpl;
    
    @Test
    public void testUploadResource() throws Exception {

    	MockMultipartFile mockedFile = new MockMultipartFile(
                "file",
                "test.mp3",
                "audio/mpeg",
                "mock file content".getBytes()
        );

        when(resourceServiceImpl.uploadResource(any(MultipartFile.class))).thenReturn(1);

        ResponseEntity<Map<String, Integer>> response = resourceServiceController.uploadResources(mockedFile);

        assertEquals(200, response.getStatusCodeValue()); 
        assertEquals(1, response.getBody().get("id"));  

        verify(resourceServiceImpl, times(1)).uploadResource(mockedFile);
    }
    
    @Test
    public void testDeleteResource() throws Exception {

    	String idList = "1,2,3";
        when(resourceServiceImpl.deleteResources(any(String.class))).thenReturn(List.of(1,2,3));

        ResponseEntity<Map<String, List<Integer>>> response = resourceServiceController.deleteResources(idList);

        assertEquals(200, response.getStatusCodeValue()); 
        assertEquals(List.of(1,2,3), response.getBody().get("ids"));  

        verify(resourceServiceImpl, times(1)).deleteResources(idList);
    }
}
