package com.epam.unit.service;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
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
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.epam.resourceservice.entity.ResourceEntity;
import com.epam.resourceservice.exceptions.BadRequestException;
import com.epam.resourceservice.exceptions.ResourceNotFoundException;
import com.epam.resourceservice.repository.ResourceServiceRepo;
import com.epam.resourceservice.service.ResourceServiceImpl;
import com.epam.resourceservice.util.ResourceServiceUtil;

import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.Bucket;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.CreateBucketResponse;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.ListBucketsResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectResponse;

@ExtendWith(SpringExtension.class)
@AutoConfigureMockMvc
@TestPropertySource("/application-test.properties")
public class ResourceServiceImplTest {

	@InjectMocks
	private ResourceServiceImpl resourceServiceImpl;

	@Mock
	private ResourceServiceRepo resourceServiceRepo;

	@Mock
	private RabbitTemplate rabbitTemplate;

	@Mock
	private S3Client s3Client;

	@Value("${config.aws.s3.url}")
	private String s3EndpointUrl;

	@Value("${config.aws.s3.bucket-name}")
	private String bucketName;

	@Value("${resource.exchange.name}")
	private String exchangeName;

	public ResourceServiceImplTest() {
		MockitoAnnotations.openMocks(this);
	}

	@BeforeEach
	void initialize() {
		ReflectionTestUtils.setField(resourceServiceImpl, "s3EndpointUrl", "https://s3.amazonaws.com");
		ReflectionTestUtils.setField(resourceServiceImpl, "bucketName", "test-bucket");
		ReflectionTestUtils.setField(resourceServiceImpl, "exchangeName", "test-exchange");
	}

	@Test
	public void testUploadResourceService() throws IOException {
		try (MockedStatic<ResourceServiceUtil> mockedStatic = mockStatic(ResourceServiceUtil.class)) {

			MockMultipartFile mockedFile = new MockMultipartFile("file", "test.mp3", "audio/mpeg",
					"mock file content".getBytes());
			mockedStatic.when(() -> ResourceServiceUtil.validateInputFile(any(byte[].class))).thenReturn(true);

			when(s3Client.createBucket(any(CreateBucketRequest.class))).thenReturn(mock(CreateBucketResponse.class));
			Bucket existingBucket = Bucket.builder().name(bucketName).build();

			ListBucketsResponse listBucketsResponse = mock(ListBucketsResponse.class);
			when(listBucketsResponse.buckets()).thenReturn(List.of(existingBucket));

			when(s3Client.listBuckets()).thenReturn(listBucketsResponse);

			when(s3Client.putObject(any(PutObjectRequest.class), any(java.nio.file.Path.class)))
					.thenReturn(mock(PutObjectResponse.class));
			ResourceEntity mockResource = new ResourceEntity();
			mockResource.setId(1);
			mockResource.setFileName(mockedFile.getOriginalFilename());

			when(resourceServiceRepo.save(any(ResourceEntity.class))).thenReturn(mockResource);

			Integer resourceId = resourceServiceImpl.uploadResource(mockedFile);

			assertNotNull(resourceId);
			assertEquals(1, resourceId);

			verify(s3Client, times(1)).listBuckets();
			verify(s3Client, times(1)).putObject(any(PutObjectRequest.class), any(java.nio.file.Path.class));
			verify(resourceServiceRepo, times(1)).save(any(ResourceEntity.class));
			verify(rabbitTemplate, times(1)).convertAndSend(eq(exchangeName), eq("reourceService.resourceId"), eq(1));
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
	public void testCreateS3BucketIfNotExists_BucketExists() {

		Bucket existingBucket = Bucket.builder().name(bucketName).build();

		ListBucketsResponse listBucketsResponse = mock(ListBucketsResponse.class);
		when(listBucketsResponse.buckets()).thenReturn(List.of(existingBucket));

		when(s3Client.listBuckets()).thenReturn(listBucketsResponse);

		resourceServiceImpl.createBucketIfNotExists();

		verify(s3Client, never()).createBucket(any(CreateBucketRequest.class));
	}

	@Test
	public void testCreateS3BucketIfNotExists_BucketNotExists() {

		ListBucketsResponse listBucketsResponse = mock(ListBucketsResponse.class);
		when(listBucketsResponse.buckets()).thenReturn(List.of());
		when(s3Client.listBuckets()).thenReturn(listBucketsResponse);

		resourceServiceImpl.createBucketIfNotExists();

		verify(s3Client, times(1)).createBucket(any(CreateBucketRequest.class));
	}

	@Test
	public void testUploadFileToS3Bucket() {
		File mockFile = new File("test.mp3");
		String fileName = "test.mp3";
		String expectedS3Url = s3EndpointUrl + "/" + bucketName + "/" + fileName;

		String result = resourceServiceImpl.uploadFileToS3Bucket(fileName, mockFile);

		assertEquals(expectedS3Url, result);

		verify(s3Client, times(1)).putObject(any(PutObjectRequest.class), any(java.nio.file.Path.class));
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
			int resourceId = 1;
			String fileName = "mockfile.mp3";
			byte[] fileData = "sample audio file content".getBytes();

			mockedStatic.when(() -> ResourceServiceUtil.validateResourceId(any(Integer.class))).thenReturn(true);

			ResourceEntity mockResource = new ResourceEntity();
			mockResource.setFileName(fileName);
			mockResource.setFilePath(bucketName);
			
			when(resourceServiceRepo.findById(resourceId)).thenReturn(Optional.of(mockResource));
			
			GetObjectResponse mockGetObjectResponse = GetObjectResponse.builder()
		            .contentType("audio/mpeg")
		            .contentLength((long) fileData.length)
		            .build();

		    ResponseBytes<GetObjectResponse> mockResponseBytes = ResponseBytes.fromByteArray(mockGetObjectResponse, fileData);

		    when(s3Client.getObjectAsBytes(any(GetObjectRequest.class))).thenReturn(mockResponseBytes);

		    ResponseEntity<ByteArrayResource> response = resourceServiceImpl.getResource(String.valueOf(resourceId));
		    
		    assertNotNull(response);
		    assertEquals("audio/mpeg", response.getHeaders().getContentType().toString());
		    assertEquals(fileData.length, response.getHeaders().getContentLength());
		    assertEquals("attachment; filename=audio.mp3", response.getHeaders().getFirst("Content-Disposition"));
		    assertArrayEquals(fileData, response.getBody().getByteArray());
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

	        mockedStatic.when(() -> ResourceServiceUtil.validateIdList(idList)).thenReturn(true);
	        when(resourceServiceRepo.existsById(1)).thenReturn(true);
	        when(resourceServiceRepo.existsById(2)).thenReturn(true);
	        when(resourceServiceRepo.existsById(3)).thenReturn(true);

	        doNothing().when(resourceServiceRepo).deleteById(any(Integer.class));
	        doNothing().when(rabbitTemplate).convertAndSend(anyString(), anyString(), anyList());
	        
			List<Integer> deletedIdList = resourceServiceImpl.deleteResources(idList);

			assertEquals(expectedDeletedIds, deletedIdList);

			verify(resourceServiceRepo, times(1)).deleteById(1);
	        verify(resourceServiceRepo, times(1)).deleteById(2);
	        verify(resourceServiceRepo, times(1)).deleteById(3);
	        verify(rabbitTemplate, times(1)).convertAndSend(exchangeName, "reourceService.resourceIdList", deletedIdList);

		}
	}
}
