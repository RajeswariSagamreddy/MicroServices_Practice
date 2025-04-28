package com.epam.resourceprocessor.service;

import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.stream.Collectors;

import org.apache.tika.metadata.Metadata;
import org.apache.tika.parser.ParseContext;
import org.apache.tika.parser.mp3.Mp3Parser;
import org.apache.tika.sax.BodyContentHandler;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.retry.annotation.Recover;
import org.springframework.retry.annotation.Retryable;
import org.springframework.retry.annotation.Backoff;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import com.epam.resourceprocessor.dto.SongMetaDataDTO;
import com.epam.resourceprocessor.util.ResourceServiceUtil;

@Service
public class ResourceProcessorService {

	@Value("${resource-service.url}")
	private String resourceServiceUrl;

	@Value("${song-service.url}")
	private String songServiceUrl;

	@Autowired
	private RestTemplate restTemplate;
	
	@SuppressWarnings("unchecked")
	public String processResourceServiceEvents(Object message) {
        if (message instanceof Integer) {
        	return processResourceId((Integer) message);
        } 
        if (message instanceof List) {
        	processResourceIdList((List<Integer>)message);
        }
		return null;
    }

	public String processResourceId(Integer resourceId) {
		byte[] resourceData = getResourceData(resourceId);

		SongMetaDataDTO songMetaData = extractMetadata(resourceData);
		songMetaData.setId(resourceId);

		SongMetaDataDTO songData = sendMetadataToSongService(songMetaData);
		if(songData.getId()==resourceId)
			return "success";
		else
			return "fail";
	}

	public void processResourceIdList(List<Integer> resourceIdList) {

		deleteSongMetadata(resourceIdList);
	}

	@Retryable(value = { RestClientException.class }, maxAttempts = 3, backoff = @Backoff(delay = 2000, multiplier = 2))
	private byte[] getResourceData(Integer resourceId) throws RestClientException {
		ResponseEntity<byte[]> response = restTemplate.getForEntity(resourceServiceUrl + "/" + resourceId,
				byte[].class);

		return response.getBody();
	}

	@Retryable(value = { RestClientException.class }, maxAttempts = 3, backoff = @Backoff(delay = 2000, multiplier = 2))
	private SongMetaDataDTO sendMetadataToSongService(SongMetaDataDTO songMetaData) {

		return restTemplate.postForEntity(songServiceUrl, songMetaData, SongMetaDataDTO.class).getBody();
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

	@Recover
	public byte[] recover(RestClientException e, String resourceId) {
		System.out.println("Recovering after failure for resource ID: " + resourceId);
		return null;
	}

	private void deleteSongMetadata(List<Integer> resourceIds) {

		String url = songServiceUrl + "?id="
				+ String.join(",", resourceIds.stream().map(String::valueOf).collect(Collectors.toList()));
		restTemplate.delete(url);
	}
}
