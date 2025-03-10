package com.epam.resourceprocessor.impl;

import java.io.ByteArrayInputStream;

import org.apache.tika.metadata.Metadata;
import org.apache.tika.parser.ParseContext;
import org.apache.tika.parser.mp3.Mp3Parser;
import org.apache.tika.sax.BodyContentHandler;
import org.springframework.stereotype.Service;

import com.epam.resourceprocessor.dto.SongMetaDataDTO;
import com.epam.resourceprocessor.util.ResourceServiceUtil;

@Service
public class ResourceProcessorImpl {
	
	public SongMetaDataDTO extractMetadata(byte[] fileData) {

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
