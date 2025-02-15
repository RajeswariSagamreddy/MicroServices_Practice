package com.epam.songservice.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.epam.songservice.dto.SongDTO;
import com.epam.songservice.service.SongServiceImpl;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/songs")
public class SongServiceController {
	
	@Autowired
	private SongServiceImpl songServiceImpl;
	
	@PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<?> uploadSongDetails(@Valid @RequestBody SongDTO songDetailsDTO,BindingResult bindingResult){
		if (bindingResult.hasErrors()) {
			return songServiceImpl.validateSongDTO(songDetailsDTO,bindingResult);
		}
		return songServiceImpl.uploadSongDetails(songDetailsDTO);
	}

	@GetMapping("/{id}")
	public ResponseEntity<SongDTO> fetchSongDetails(@PathVariable("id") Integer id){
		return songServiceImpl.getSongDetails(id);
	}
	
	@DeleteMapping
	public ResponseEntity<Map<String, List<Integer>>> deleteResources(@RequestParam("id") String idList){
		List<Integer> deletedIds = songServiceImpl.deleteSongdata(idList);
        return ResponseEntity.ok(Map.of("ids", deletedIds));
	}
}
