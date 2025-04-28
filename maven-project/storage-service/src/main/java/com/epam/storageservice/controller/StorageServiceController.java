package com.epam.storageservice.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.epam.storageservice.entity.StorageEntity;
import com.epam.storageservice.service.StorageServiceImpl;

@RestController
@RequestMapping("/storages")
public class StorageServiceController {
	
	@Autowired
	private StorageServiceImpl storageServiceImpl;
	
	@PostMapping
	public ResponseEntity<Map<String,Integer>> createStorage(@RequestBody StorageEntity storageObj){
		return storageServiceImpl.saveStorage(storageObj);
		
	}
	
	@GetMapping
	public ResponseEntity<List<StorageEntity>> getStorage(){
		return storageServiceImpl.getStoragesList();
	}
	
	@DeleteMapping
	public ResponseEntity<Map<String, List<Integer>>> deleteStorages(@RequestParam("id") String idList){
		return storageServiceImpl.deleteStorages(idList);
         
	}
}
