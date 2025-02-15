package com.epam.resourceservice.service;

import java.io.ByteArrayInputStream;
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
import com.epam.resourceservice.dto.SongMetaDataDTO;
import com.epam.resourceservice.entity.ResourceEntity;
import com.epam.resourceservice.exceptions.BadRequestException;
import com.epam.resourceservice.exceptions.ResourceNotFoundException;
import com.epam.resourceservice.repository.ResourceServiceRepo;
import com.epam.resourceservice.util.ResourceServiceUtil;

@Service
public class ResourceServiceImpl {

	@Autowired
	private ResourceServiceRepo resourceServiceRepo;

	@Autowired
	private RestTemplate restTemplate;

	@Value("${song-service.url}")
	private String SONG_SERVICE_URL;
	
	@SuppressWarnings("unchecked")
	public Integer uploadResource(byte[] file) {

		if (!ResourceServiceUtil.validateInputFile(file))
			throw new BadRequestException("The request body is invalid MP3");

		ResourceEntity resource = new ResourceEntity();
		resource.setMp3File(file);

		resource = resourceServiceRepo.save(resource);

		SongMetaDataDTO songMetaData = extractMetadata(file);
		songMetaData.setId(resource.getId());

		// save associated song metadata in song service
		Map<String, Integer> response = sendMetadataToSongService(resource.getId(), songMetaData).getBody();

		if(response.get("id") == resource.getId())
			return resource.getId();
		
		return null;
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

			byte[] fileBytes = resource.getMp3File();

			ByteArrayResource byteArrayResource = new ByteArrayResource(fileBytes);
			
			return ResponseEntity.ok().contentType(MediaType.valueOf("audio/mpeg")) // For MP3 files
					.contentLength(fileBytes.length).header("Content-Disposition", "attachment; filename=audio.mp3")
					.body(byteArrayResource);
			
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
		if(deletedIds.size() > 0)
			deleteSongMetadata(deletedIds);

		return deletedIds;
	}

	private void deleteSongMetadata(List<Integer> resourceIds) {

		String url = SONG_SERVICE_URL + "?id="
				+ String.join(",", resourceIds.stream().map(String::valueOf).collect(Collectors.toList()));
		restTemplate.delete(url);
	}

	private SongMetaDataDTO extractMetadata(byte[] fileData) {

		Metadata metadata = new Metadata();
		BodyContentHandler handler = new BodyContentHandler();

		Mp3Parser mp3Parser = new Mp3Parser();
		ParseContext pcontext = new ParseContext();

		try (ByteArrayInputStream inputStream = new ByteArrayInputStream(fileData)) {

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
