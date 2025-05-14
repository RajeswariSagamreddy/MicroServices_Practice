package com.epam.resourceservice.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.epam.resourceservice.service.ResourceServiceImpl;

@RestController
@RequestMapping("/resources")
public class ResourceServiceController {
	
	@Autowired
	private ResourceServiceImpl resourceServiceImpl;
	
	@PostMapping
	public ResponseEntity<Map<String, Integer>> uploadResources(@RequestBody MultipartFile file) {
		
		Integer resourceId = resourceServiceImpl.uploadResource(file);
		return ResponseEntity.ok(Map.of("id", resourceId));
	}

	@GetMapping("/{id}")
	public ResponseEntity<ByteArrayResource> fetchResource(@PathVariable("id") String id){
		return resourceServiceImpl.getResource(id);
	}
	
	@DeleteMapping
	public ResponseEntity<Map<String, List<Integer>>> deleteResources(@RequestParam("id") String idList){
		List<Integer> deletedIds = resourceServiceImpl.deleteResources(idList);
        return ResponseEntity.ok(Map.of("ids", deletedIds));
	}
}
