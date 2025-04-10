//package com.epam.contracttest;
//
//import org.junit.jupiter.api.BeforeEach;
//import org.junit.jupiter.api.Test;
//import org.junit.jupiter.api.extension.ExtendWith;
//import org.mockito.InjectMocks;
//import org.mockito.Mock;
//import org.mockito.junit.jupiter.MockitoExtension;
//import org.springframework.amqp.rabbit.core.RabbitTemplate;
//import org.springframework.test.context.junit.jupiter.SpringExtension;
//import org.springframework.web.multipart.MultipartFile;
//
//import com.epam.resourceservice.entity.ResourceEntity;
//import com.epam.resourceservice.repository.ResourceServiceRepo;
//import com.epam.resourceservice.service.ResourceServiceImpl;
//
//import software.amazon.awssdk.services.s3.S3Client;
//
//import static org.mockito.ArgumentMatchers.any;
//import static org.mockito.Mockito.verify;
//import static org.mockito.Mockito.when;
//
//import java.util.List;
//
//import static org.mockito.Mockito.times;
//
//@ExtendWith({SpringExtension.class, MockitoExtension.class})
//public class ResourceServiceContractTest {
//
//    @InjectMocks
//    private ResourceServiceImpl resourceServiceImpl;
//
//    @Mock
//    private RabbitTemplate rabbitTemplate;
//
//    @Mock
//    private ResourceServiceRepo resourceServiceRepo;
//
//    @Mock
//    private S3Client s3Client;
//
//    @Mock
//    private MultipartFile file;
//
//    @BeforeEach
//    void setUp() {
//        // Mocking any setup required for the test
//    }
//
//    @Test
//    void testUploadResource_sendsMessageToRabbitMQ() throws Exception {
//        String fileName = "test.mp3";
//        String filePath = "src/test/resources/test.mp3";
//
//        when(file.getOriginalFilename()).thenReturn(fileName);
//        when(file.getBytes()).thenReturn(new byte[0]); // Mock valid MP3 data
//        when(resourceServiceRepo.save(any(ResourceEntity.class))).thenReturn(new ResourceEntity());
//
//        resourceServiceImpl.uploadResource(file);
//
//        verify(rabbitTemplate, times(1)).convertAndSend(
//            "resourceService.resourceId",  
//            1  
//        );
//    }
//
//    @Test
//    void testDeleteResources_sendsMessageToRabbitMQ() {
//        // Mock data for deletion
//        String idList = "1,2,3";
//        List<Integer> deletedIds = List.of(1, 2, 3);
//
//        // Mock repository interaction
//        when(resourceServiceRepo.existsById(1)).thenReturn(true);
//        when(resourceServiceRepo.existsById(2)).thenReturn(true);
//        when(resourceServiceRepo.existsById(3)).thenReturn(true);
//        when(resourceServiceRepo.deleteById(1)).thenReturn();
//        when(resourceServiceRepo.deleteById(2)).thenReturn();
//        when(resourceServiceRepo.deleteById(3)).thenReturn();
//
//        // Call the service method
//        List<Integer> deletedResources = resourceServiceImpl.deleteResources(idList);
//
//        // Verify that the correct message was sent to RabbitMQ
//        verify(rabbitTemplate, times(1)).convertAndSend(
//            "resourceService.resourceIdList",  // Exchange name and routing key
//            deletedIds  // List of deleted IDs
//        );
//    }
//}
//


