package com.epam.integration;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;

import com.epam.resourceservice.ResourceServiceApplication;
import com.epam.resourceservice.controller.ResourceServiceController;
import com.epam.resourceservice.service.ResourceServiceImpl;

@WebMvcTest(ResourceServiceController.class)
@ContextConfiguration(classes = ResourceServiceApplication.class)
public class ResourceControllerIT {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ResourceServiceImpl resourceServiceImpl;

    @Test
    public void testUploadResources() throws Exception {
        when(resourceServiceImpl.uploadResource(any())).thenReturn(1);

        MockMultipartFile mockFile = new MockMultipartFile(
        	    "file",                     
        	    "test.mp3",           
        	    "audio/mpeg",               
        	    "mock mp3 file content".getBytes() 
        	);

        mockMvc.perform(multipart("/resources")
                .file(mockFile)
                .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    public void testFetchResource() throws Exception {
    	byte[] mp3Data = "mock mp3 file content".getBytes();
        ByteArrayResource resource = new ByteArrayResource(mp3Data);
        when(resourceServiceImpl.getResource(anyString())).thenReturn(
        	    ResponseEntity.ok()
        	        .contentLength(mp3Data.length)
        	        .contentType(MediaType.valueOf("audio/mpeg"))
        	        .body(resource)
        	);
        mockMvc.perform(get("/resources/{id}", "1")
                .accept(MediaType.APPLICATION_OCTET_STREAM))
                .andExpect(status().isOk())
                .andExpect(content().string("mock mp3 file content"));
    }

    @Test
    public void testDeleteResources() throws Exception {
        when(resourceServiceImpl.deleteResources(any())).thenReturn(List.of(1,2,3));

        mockMvc.perform(delete("/resources")
                .param("id", "1,2,3")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ids").isArray())
                .andExpect(jsonPath("$.ids[0]").value(1));
    }
}