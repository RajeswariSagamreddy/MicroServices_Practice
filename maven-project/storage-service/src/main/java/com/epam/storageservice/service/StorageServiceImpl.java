package com.epam.storageservice.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.epam.storageservice.entity.StorageEntity;
import com.epam.storageservice.exceptions.BadRequestException;
import com.epam.storageservice.repository.StorageServiceRepository;

@Service
public class StorageServiceImpl {

	@Autowired
	StorageServiceRepository storageServiceRepo;

	public ResponseEntity<Map<String, Integer>> saveStorage(StorageEntity storageObj) {
		if (storageObj == null)
			throw new BadRequestException("Validation errors in the request body.");

		StorageEntity savedObj = storageServiceRepo.save(storageObj);

		return ResponseEntity.ok(Map.of("id", savedObj.getId()));
	}

	public ResponseEntity<List<StorageEntity>> getStoragesList() {
		Iterable<StorageEntity> storageObjList = storageServiceRepo.findAll();
		List<StorageEntity> returnList = new ArrayList<>();
		for (StorageEntity storageObj : storageObjList) {
			returnList.add(storageObj);
		}
		return ResponseEntity.ok(returnList);
	}

	public ResponseEntity<Map<String, List<Integer>>> deleteStorages(String idList) {
		if (!validateIdList(idList))
			throw new BadRequestException("CSV string format is invalid or exceeds length restrictions.");

		List<Integer> deletedIds = new ArrayList<>();
		String[] idsArray = idList.split(",");

		for (String idStr : idsArray) {
			Integer id = Integer.parseInt(idStr);
			if (storageServiceRepo.existsById(id)) {
				storageServiceRepo.deleteById(id);
				deletedIds.add(id);
			}
		}
		return ResponseEntity.ok(Map.of("ids",deletedIds));
	}
	
	private boolean validateIdList(String idList) {

		if (idList.length() < 200 && idList.matches("^\\d+(,\\d+)*$"))
			return true;
		return false;
	}
}
