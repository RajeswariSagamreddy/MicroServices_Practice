package com.epam.songservice.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.validation.BindingResult;

import com.epam.songservice.dto.SongDTO;
import com.epam.songservice.entity.SongEntity;
import com.epam.songservice.exceptions.BadRequestException;
import com.epam.songservice.exceptions.DataConflictException;
import com.epam.songservice.exceptions.ResourceNotFoundException;
import com.epam.songservice.repository.SongServiceRepo;
import com.epam.songservice.util.SongServiceUtil;

@Service
public class SongServiceImpl{

	@Autowired
	private SongServiceRepo songServiceRepo;
	
	@Autowired
	private ModelMapper modelMapper;
	
	public ResponseEntity<Map<String, Integer>> uploadSongDetails(SongDTO songDetailsDTO, BindingResult bindingResult) {
		
		if (bindingResult.hasErrors())
			validateSongDTO(songDetailsDTO,bindingResult);
		
		if(songServiceRepo.existsById(songDetailsDTO.getId()))
			throw new DataConflictException("Metadata for this ID already exists.");
		
		SongEntity savedEntity = songServiceRepo.save(modelMapper.map(songDetailsDTO,SongEntity.class));
		
		return new ResponseEntity<>(Map.of("id",savedEntity.getId()), HttpStatus.OK);
	}

	public void validateSongDTO(SongDTO songDetailsDTO, BindingResult bindingResult) {
		
		throw new BadRequestException(SongServiceUtil.validateSongDTO(songDetailsDTO,bindingResult));
	}

	public ResponseEntity<SongDTO> getSongDetails(Integer id) {
		
		if(!SongServiceUtil.validateResourceId(id))
			throw new BadRequestException("The provided ID is invalid (e.g., contains letters, decimals, is negative, or zero).");
		
		SongEntity responseEntity = songServiceRepo.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Song metadata is missing or contains errors."));
		
        return new ResponseEntity<>(modelMapper.map(responseEntity, SongDTO.class), HttpStatus.OK);
	}

	
	public ResponseEntity<Map<String,List<Integer>>> deleteSongdata(String idList) {
		
		if(!SongServiceUtil.validateIdList(idList))
			throw new BadRequestException("CSV string format is invalid or exceeds length restrictions.");
		
		List<Integer> deletedIds = new ArrayList<>();
        String[] idsArray = idList.split(",");
        
        for (String idStr : idsArray) {
            Integer id = Integer.parseInt(idStr);
            if (songServiceRepo.existsById(id)) {
            	songServiceRepo.deleteById(id);
                deletedIds.add(id);
            }
        }

        return new ResponseEntity<>(Map.of("ids",deletedIds), HttpStatus.OK);
	}

}
