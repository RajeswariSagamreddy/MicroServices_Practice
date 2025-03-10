package com.epam.resourceprocessor.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.epam.resourceprocessor.dto.SongMetaDataDTO;
import com.epam.resourceprocessor.impl.ResourceProcessorImpl;

@RestController
public class ResourceProcessorController {

	@Autowired
	public ResourceProcessorImpl resourceServiceImpl;
	
	@GetMapping
	public SongMetaDataDTO extractSongMetaDataFromMP3File(@RequestBody byte[] file) {
		return resourceServiceImpl.extractMetadata(file);
	}
}
