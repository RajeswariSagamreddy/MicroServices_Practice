package com.epam.unit.service;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.mockStatic;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.MockitoAnnotations;
import org.slf4j.MDC;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import com.epam.resourceservice.dto.StorageTypeDTO;
import com.epam.resourceservice.entity.ResourceEntity;
import com.epam.resourceservice.exceptions.BadRequestException;
import com.epam.resourceservice.exceptions.ResourceNotFoundException;
import com.epam.resourceservice.repository.ResourceServiceRepo;
import com.epam.resourceservice.service.ResourceServiceImpl;
import com.epam.resourceservice.service.StorageHandlerService;
import com.epam.resourceservice.service.StorageServiceClient;
import com.epam.resourceservice.util.ResourceServiceUtil;

import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

@ExtendWith(SpringExtension.class)
@AutoConfigureMockMvc
@TestPropertySource("/application-test.properties")
public class ResourceServiceImplTest {

	@InjectMocks
	private ResourceServiceImpl resourceServiceImpl;
	
	@Mock
	private StorageHandlerService storageHandlerService;

	@Mock
	private ResourceServiceRepo resourceServiceRepo;

	@Mock
	private RabbitTemplate rabbitTemplate;

	@Mock
	private S3Client s3Client;

	@Mock
	private RestTemplate restTemplate;
	
	@Mock
	private StorageServiceClient storageClient;
	
	@Value("${resource.exchange.name}")
	private String exchangeName;
	
	@Value("${storage.service.url}")
	private String storageServiceUrl;
	
	@Value("${resource.routing.single}")
    private String singleRoutingKey;
	
	@Value("${resource.routing.bulk}")
    private String bulkRoutingKey;
	
	private final String STAGING = "staging";
	
	private final String PERMANENT = "permanent";
	
	public ResourceServiceImplTest() {
		MockitoAnnotations.openMocks(this);
	}

	@BeforeEach
	void initialize() {
		ReflectionTestUtils.setField(resourceServiceImpl, "exchangeName", "test-exchange");
		ReflectionTestUtils.setField(resourceServiceImpl, "singleRoutingKey", "resource.single");
		ReflectionTestUtils.setField(resourceServiceImpl, "bulkRoutingKey", "resource.bulk");
		ReflectionTestUtils.setField(resourceServiceImpl, "storageServiceUrl", "http://mock-storage-service/api/storage");
	}

	@Test
	public void testUploadResourceService() throws IOException {
	    try (MockedStatic<ResourceServiceUtil> mockedStatic = mockStatic(ResourceServiceUtil.class)) {

	        MockMultipartFile mockedFile = new MockMultipartFile("file", "test.mp3", "audio/mpeg",
	                "mock file content".getBytes());
	        mockedStatic.when(() -> ResourceServiceUtil.validateInputFile(any(byte[].class))).thenReturn(true);

	        ResourceEntity mockResource = new ResourceEntity();
	        mockResource.setId(1);

	        when(storageHandlerService.processFileStorage(any(MultipartFile.class), any(File.class), eq(STAGING), isNull()))
	                .thenReturn(mockResource);

	        String traceId = "1234-5678";
	        MDC.put("X-Trace-Id", traceId);

	        doAnswer(invocation -> {
	            Object[] args = invocation.getArguments();

	            MessagePostProcessor processor = (MessagePostProcessor) args[3];

	            MessageProperties messageProperties = new MessageProperties();
	            Message message = new Message(new byte[0], messageProperties);

	            processor.postProcessMessage(message);

	            assertEquals(traceId, message.getMessageProperties().getHeaders().get("X-Trace-Id"));

	            return "success";
	        }).when(rabbitTemplate).convertSendAndReceive(
	            eq(exchangeName),
	            eq(singleRoutingKey),
	            eq(1),
	            any(MessagePostProcessor.class)
	        );

	        when(storageHandlerService.processFileStorage(any(MultipartFile.class), any(File.class), eq(PERMANENT), eq(1)))
	                .thenReturn(mockResource);

	        Integer resourceId = resourceServiceImpl.uploadResource(mockedFile);

	        assertNotNull(resourceId);
	        assertEquals(1, resourceId);

	        verify(storageHandlerService, times(1)).processFileStorage(any(MultipartFile.class), any(File.class), eq(STAGING), isNull());
	        verify(storageHandlerService, times(1)).processFileStorage(any(MultipartFile.class), any(File.class), eq(PERMANENT), eq(1));
	        verify(rabbitTemplate, times(1)).convertSendAndReceive(eq(exchangeName), eq(singleRoutingKey), eq(1), any(MessagePostProcessor.class));
	    }
	}


	@Test
	public void testUploadResource_InvalidFile() throws IOException {
		try (MockedStatic<ResourceServiceUtil> mockedStatic = mockStatic(ResourceServiceUtil.class)) {
			MockMultipartFile file = new MockMultipartFile("file", "test.txt", "text/plain",
					"invalid file content".getBytes());

			when(ResourceServiceUtil.validateInputFile(any(byte[].class))).thenReturn(false);

			BadRequestException exception = assertThrows(BadRequestException.class,
					() -> resourceServiceImpl.uploadResource(file));

			assertEquals("The request body is invalid MP3", exception.getMessage());

			verifyNoInteractions(resourceServiceRepo);
			verifyNoInteractions(rabbitTemplate);
			verify(s3Client, never()).putObject(any(PutObjectRequest.class), any(java.nio.file.Path.class));
		}
	}

	@Test
	public void testUploadResource_IOException() throws IOException {
		MockMultipartFile file = mock(MockMultipartFile.class);
		when(file.getBytes()).thenThrow(new IOException("Mock IOException"));

		RuntimeException exception = assertThrows(RuntimeException.class,
				() -> resourceServiceImpl.uploadResource(file));

		assertEquals(exception.getMessage(),"Invalid file");
	}

	@Test
	public void testGetResource_InvalidResourceId() {
		try (MockedStatic<ResourceServiceUtil> mockedStatic = mockStatic(ResourceServiceUtil.class)) {
			String resourceId = "1d";
			when(ResourceServiceUtil.validateResourceId(any(Integer.class))).thenReturn(false);

			BadRequestException exception = assertThrows(BadRequestException.class,
					() -> resourceServiceImpl.getResource(resourceId));

			assertEquals("The provided ID is invalid (e.g., contains letters, decimals, is negative, or zero).", exception.getMessage());

			verifyNoInteractions(resourceServiceRepo);
			verifyNoInteractions(s3Client);
			verify(s3Client, never()).getObject(any(GetObjectRequest.class), any(java.nio.file.Path.class));
		}
	}
	
	@Test
	public void testGetResource_ResourceNotFound() {
		try (MockedStatic<ResourceServiceUtil> mockedStatic = mockStatic(ResourceServiceUtil.class)) {
			String resourceId = "100";
			when(ResourceServiceUtil.validateResourceId(any(Integer.class))).thenReturn(true);

			ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
					() -> resourceServiceImpl.getResource(resourceId));

			assertEquals("Resource with the specified ID does not exist", exception.getMessage());

			verifyNoInteractions(s3Client);
			verify(s3Client, never()).getObject(any(GetObjectRequest.class), any(java.nio.file.Path.class));
		}
	}
	
	@Test
	public void testGetResourceService() throws IOException {
		try (MockedStatic<ResourceServiceUtil> mockedStatic = mockStatic(ResourceServiceUtil.class)) {
			byte[] fileData = "sample audio file content".getBytes();

			mockedStatic.when(() -> ResourceServiceUtil.validateResourceId(any(Integer.class))).thenReturn(true);

			int resourceId = 1;

	        // Mock ResourceEntity
	        ResourceEntity resourceEntity = new ResourceEntity();
	        resourceEntity.setId(resourceId);
	        resourceEntity.setFileName("test.mp3");
	        resourceEntity.setFileState("staging");
	        when(resourceServiceRepo.findById(resourceId)).thenReturn(Optional.of(resourceEntity));
	        StorageTypeDTO stagingStorage = new StorageTypeDTO(1,"staging", "bucket-staging", "staging/");
	        when(storageClient.getStorageDetails()).thenReturn(List.of(stagingStorage));

	        GetObjectResponse mockGetObjectResponse = GetObjectResponse.builder()
		            .contentType("audio/mpeg")
		            .contentLength((long) fileData.length)
		            .build();

		    ResponseBytes<GetObjectResponse> mockResponseBytes = ResponseBytes.fromByteArray(mockGetObjectResponse, fileData);

		    when(s3Client.getObjectAsBytes(any(GetObjectRequest.class))).thenReturn(mockResponseBytes);

	        ResponseEntity<ByteArrayResource> response = resourceServiceImpl.getResource("1");

	        assertNotNull(response);
	        assertEquals(200, response.getStatusCodeValue());
	        assertEquals("audio/mpeg", response.getHeaders().getContentType().toString());
	        assertTrue(response.getBody() instanceof ByteArrayResource);

	        verify(resourceServiceRepo, times(1)).findById(resourceId);
	        verify(s3Client, times(1)).getObjectAsBytes(any(GetObjectRequest.class));
		}
	}
	
	@Test
	public void testDeleteResource_InvalidResourceId() {
		try (MockedStatic<ResourceServiceUtil> mockedStatic = mockStatic(ResourceServiceUtil.class)) {
			String resourceId = "1d";
			mockedStatic.when(() -> ResourceServiceUtil.validateResourceId(any(Integer.class))).thenReturn(false);

			BadRequestException exception = assertThrows(BadRequestException.class,
					() -> resourceServiceImpl.getResource(resourceId));

			assertEquals("The provided ID is invalid (e.g., contains letters, decimals, is negative, or zero).", exception.getMessage());

			verifyNoInteractions(resourceServiceRepo);
			verifyNoInteractions(s3Client);
			verify(s3Client, never()).getObject(any(GetObjectRequest.class), any(java.nio.file.Path.class));
		}
	}
	
	@Test
	public void testDeleteResource_validIdList() {
		try (MockedStatic<ResourceServiceUtil> mockedStatic = mockStatic(ResourceServiceUtil.class)) {
			String idList = "1,2,3";
	        List<Integer> expectedDeletedIds = Arrays.asList(1, 2, 3);
	        String traceId = "1234-5678";
	        MDC.put("X-Trace-Id", traceId);
	        mockedStatic.when(() -> ResourceServiceUtil.validateIdList(idList)).thenReturn(true);
	        when(resourceServiceRepo.existsById(1)).thenReturn(true);
	        when(resourceServiceRepo.existsById(2)).thenReturn(true);
	        when(resourceServiceRepo.existsById(3)).thenReturn(true);

	        doNothing().when(resourceServiceRepo).deleteById(any(Integer.class));
//	        doNothing().when(rabbitTemplate).convertAndSend(anyString(), anyString(), anyList());
	        doAnswer(invocation -> {
	            Object[] args = invocation.getArguments();
	            MessagePostProcessor messagePostProcessor = (MessagePostProcessor) args[3];

	            MessageProperties props = new MessageProperties();
	            Message message = new Message(new byte[0], props);

	            messagePostProcessor.postProcessMessage(message);

	            assertEquals("1234-5678", props.getHeaders().get("X-Trace-Id"));

	            return null;
	        }).when(rabbitTemplate).convertAndSend(
	            eq("test-exchange"),
	            eq("resource.bulk"),
	            eq(expectedDeletedIds),
	            any(MessagePostProcessor.class)
	        );
	        
			List<Integer> deletedIdList = resourceServiceImpl.deleteResources(idList);

			assertEquals(expectedDeletedIds, deletedIdList);

			verify(resourceServiceRepo, times(1)).deleteById(1);
	        verify(resourceServiceRepo, times(1)).deleteById(2);
	        verify(resourceServiceRepo, times(1)).deleteById(3);
	        verify(rabbitTemplate, times(1)).convertAndSend(eq("test-exchange"), eq("resource.bulk"), eq(expectedDeletedIds), any(MessagePostProcessor.class));
		}
	}
}
