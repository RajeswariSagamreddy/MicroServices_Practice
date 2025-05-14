package com.epam.resourceprocessor.service;

import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import org.apache.tika.metadata.Metadata;
import org.apache.tika.parser.ParseContext;
import org.apache.tika.parser.mp3.Mp3Parser;
import org.apache.tika.sax.BodyContentHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.converter.MessageConverter;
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
	
	@Value("${resource.exchange.name}")
	private String exchangeName;
	
	@Autowired
	private RestTemplate restTemplate;
	
	@Autowired
    private MessageConverter messageConverter;
	
	private static final Logger logger = LoggerFactory.getLogger(ResourceProcessorService.class);
	
	@RabbitListener(queues = "resource-queue")
    public String processResourceId(Message message) {
        try {
        	logger.info("start of processResourceId method");
            String traceId = (String) message.getMessageProperties().getHeaders().get("X-Trace-Id");
            if (traceId == null) {
                traceId = UUID.randomUUID().toString(); // fallback
            }
            MDC.put("X-Trace-Id", traceId);

            Integer resourceId = (Integer) messageConverter.fromMessage(message);

            byte[] resourceData = getResourceData(resourceId);
            SongMetaDataDTO songMetaData = extractMetadata(resourceData);
            songMetaData.setId(resourceId);

            Integer responseId = sendMetadataToSongService(songMetaData);
            return responseId.equals(resourceId) ? "success" : "fail";

        } catch (Exception ex) {
        	logger.error("Error in processing rabbitmq message " + message, ex);
            return "fail";
        } finally {
            MDC.remove("X-Trace-Id");
        }
    }

    @RabbitListener(queues = "resource-list-queue")
    public void processResourceIdList(Message message) {
        try {
            String traceId = (String) message.getMessageProperties().getHeaders().get("X-Trace-Id");
            if (traceId == null) {
                traceId = UUID.randomUUID().toString();
            }
            MDC.put("X-Trace-Id", traceId);

            @SuppressWarnings("unchecked")
            List<Integer> resourceIdList = (List<Integer>) messageConverter.fromMessage(message);

            deleteSongMetadata(resourceIdList);
        } finally {
            MDC.remove("X-Trace-Id");
        }
    }
    
	@Retryable(value = { RestClientException.class }, maxAttempts = 3, backoff = @Backoff(delay = 2000, multiplier = 2))
	private byte[] getResourceData(Integer resourceId) throws RestClientException {
		ResponseEntity<byte[]> response = restTemplate.getForEntity(resourceServiceUrl + "/" + resourceId,
				byte[].class);

		return response.getBody();
	}

	@SuppressWarnings("unchecked")
	@Retryable(value = { RestClientException.class }, maxAttempts = 3, backoff = @Backoff(delay = 2000, multiplier = 2))
	private Integer sendMetadataToSongService(SongMetaDataDTO songMetaData) {

		Map<String,Integer> response = restTemplate.postForEntity(songServiceUrl, songMetaData, Map.class).getBody();
		if (response == null || !response.containsKey("id")) {
		    throw new RuntimeException("Invalid response from song service");
		}
		return response.get("id");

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

		} catch (Exception ex) {
			logger.error("Error in extracting song metadata" , ex);
			throw new RuntimeException("Error extracting metadata from MP3 file", ex);
		}
	}

	@Recover
	public byte[] recover(RestClientException e, Integer resourceId) {
		logger.info("Recovering after failure for resource ID: " + resourceId);
		return null;
	}

	private void deleteSongMetadata(List<Integer> resourceIds) {

		String url = songServiceUrl + "?id="
				+ String.join(",", resourceIds.stream().map(String::valueOf).collect(Collectors.toList()));
		restTemplate.delete(url);
	}
}
