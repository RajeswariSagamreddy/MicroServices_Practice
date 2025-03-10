package com.epam.resourceservice.service;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.apache.tika.metadata.Metadata;
import org.apache.tika.parser.ParseContext;
import org.apache.tika.parser.mp3.Mp3Parser;
import org.apache.tika.sax.BodyContentHandler;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import com.epam.resourceservice.dto.SongMetaDataDTO;
import com.epam.resourceservice.entity.ResourceEntity;
import com.epam.resourceservice.exceptions.BadRequestException;
import com.epam.resourceservice.exceptions.ResourceNotFoundException;
import com.epam.resourceservice.repository.ResourceServiceRepo;
import com.epam.resourceservice.util.ResourceServiceUtil;

import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.Bucket;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectResponse;

@Service
public class ResourceServiceImpl {

	@Value("${song-service.url}")
	private String SONG_SERVICE_URL;

	@Value("${config.aws.s3.bucket-name}")
	private String bucketName;

	@Value("${config.aws.s3.url}")
	private String s3EndpointUrl;

	@Autowired
	private ResourceServiceRepo resourceServiceRepo;

	@Autowired
	private RestTemplate restTemplate;

	@Autowired
	private S3Client s3Client;
	
	@SuppressWarnings("unchecked")
	public Integer uploadResource(MultipartFile file) {

		try {
			if (null != file && !ResourceServiceUtil.validateInputFile(file.getBytes()))
				throw new BadRequestException("The request body is invalid MP3");
			
			File convertedFile = new File(System.getProperty("java.io.tmpdir") + "/" + file.getOriginalFilename());
	        file.transferTo(convertedFile);
	        
			createBucketIfNotExists();
			String uploadedFilePathUrl = uploadFileToS3Bucket(file.getOriginalFilename(),convertedFile);

			ResourceEntity resource = new ResourceEntity();
			resource.setFileName(file.getOriginalFilename());
			resource.setFilePath(uploadedFilePathUrl);

			resource = resourceServiceRepo.save(resource);

			SongMetaDataDTO songMetaData = extractMetadata(convertedFile);
			songMetaData.setId(resource.getId());

			// save associated song metadata in song service
			Map<String, Integer> response = sendMetadataToSongService(resource.getId(), songMetaData).getBody();

			if (response.get("id") == resource.getId())
				return resource.getId();

		} catch (IOException ex) {
			throw new RuntimeException("Invalid file", ex);
		}
		return null;
	}

	private void createBucketIfNotExists() {
		
		List<Bucket> buckets = s3Client.listBuckets().buckets();

        // Check if the bucket already exists
        boolean bucketExists = buckets.stream()
                .anyMatch(bucket -> bucket.name().equals(bucketName));

        if (!bucketExists) {
            // Create the bucket if it doesn't exist
            CreateBucketRequest createBucketRequest = CreateBucketRequest.builder()
                    .bucket(bucketName)
                    .build();

            s3Client.createBucket(createBucketRequest);
        }
    }
	
	private String uploadFileToS3Bucket(String fileName, File file) {
		
		PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                .bucket(bucketName)
                .key(fileName)
                .build();

        s3Client.putObject(putObjectRequest, Paths.get(file.getPath()));
		
		return s3EndpointUrl + "/" + bucketName + "/" + fileName;
	}

	@SuppressWarnings("rawtypes")
	private ResponseEntity<Map> sendMetadataToSongService(Integer resourceId, SongMetaDataDTO songMetaData) {

		return restTemplate.postForEntity(SONG_SERVICE_URL, songMetaData, Map.class);
	}

	public ResponseEntity<ByteArrayResource> getResource(String id) {

		try {
			int resourceId = Integer.parseInt(id);
			if (!ResourceServiceUtil.validateResourceId(resourceId))
				throw new BadRequestException(
						"The provided ID is invalid (e.g., contains letters, decimals, is negative, or zero).");

			if (!resourceServiceRepo.existsById(resourceId))
				throw new ResourceNotFoundException("Resource with the specified ID does not exist");

			ResourceEntity resource = resourceServiceRepo.findById(resourceId)
					.orElseThrow(() -> new ResourceNotFoundException("Resource not found"));

			GetObjectRequest request = GetObjectRequest.builder().bucket(bucketName).key(resource.getFileName())
					.build();

			ResponseBytes<?> objectBytes = s3Client.getObjectAsBytes(request);

			return ResponseEntity.ok().contentType(MediaType.valueOf("audio/mpeg")) // For MP3 files
					.contentLength(objectBytes.asByteArray().length)
					.header("Content-Disposition", "attachment; filename=audio.mp3")
					.body(new ByteArrayResource(objectBytes.asByteArray()));

		} catch (NumberFormatException e) {
			throw new BadRequestException(
					"The provided ID is invalid (e.g., contains letters, decimals, is negative, or zero).");
		}
	}

	public List<Integer> deleteResources(String idList) {

		if (!ResourceServiceUtil.validateIdList(idList))
			throw new BadRequestException("CSV string format is invalid or exceeds length restrictions.");

		List<Integer> deletedIds = new ArrayList<>();
		String[] idsArray = idList.split(",");

		for (String idStr : idsArray) {
			Integer id = Integer.parseInt(idStr);
			if (resourceServiceRepo.existsById(id)) {
				resourceServiceRepo.deleteById(id);
				deletedIds.add(id);
			}
		}
		if (deletedIds.size() > 0)
			deleteSongMetadata(deletedIds);

		return deletedIds;
	}

	private void deleteSongMetadata(List<Integer> resourceIds) {

		String url = SONG_SERVICE_URL + "?id="
				+ String.join(",", resourceIds.stream().map(String::valueOf).collect(Collectors.toList()));
		restTemplate.delete(url);
	}

	private SongMetaDataDTO extractMetadata(File audioFile) {

		Metadata metadata = new Metadata();
		BodyContentHandler handler = new BodyContentHandler();

		Mp3Parser mp3Parser = new Mp3Parser();
		ParseContext pcontext = new ParseContext();

		try (FileInputStream inputStream = new FileInputStream(audioFile);) {

			mp3Parser.parse(inputStream, handler, metadata, pcontext);

			// Extracting the metadata fields that are needed
			String name = metadata.get("xmpDM:album");
			String artist = metadata.get("xmpDM:artist");
			String album = metadata.get("xmpDM:album");
			String duration = metadata.get("xmpDM:duration");
			String year = metadata.get("xmpDM:releaseDate");

			// Create and return the DTO with the extracted metadata
			SongMetaDataDTO songMetadata = new SongMetaDataDTO();
			songMetadata.setName(name != null ? name : "Unknown");
			songMetadata.setArtist(artist != null ? artist : "Unknown");
			songMetadata.setAlbum(album != null ? album : "Unknown");
			songMetadata.setDuration(duration != null ? ResourceServiceUtil.formatTime(duration) : "00:00");
			songMetadata.setYear(year != null ? year.substring(0, 4) : "");

			return songMetadata;

		} catch (Exception e) {
			throw new RuntimeException("Error extracting metadata from MP3 file", e);
		}
	}
}
