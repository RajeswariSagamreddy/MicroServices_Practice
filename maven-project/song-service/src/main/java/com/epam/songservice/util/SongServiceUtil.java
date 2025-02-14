package com.epam.songservice.util;

import java.util.HashMap;
import java.util.Map;

import org.springframework.validation.BindingResult;

import com.epam.songservice.dto.SongDTO;
import com.epam.songservice.exceptions.ValidationErrorResponse;

public class SongServiceUtil {
	
	
	public static ValidationErrorResponse validateSongDTO(SongDTO songDetailsDTO,BindingResult bindingResult) {

		Map<String, String> errorDetails = new HashMap<>();

        bindingResult.getFieldErrors().forEach(fieldError -> {
            errorDetails.put(fieldError.getField(), fieldError.getDefaultMessage());
        });

        ValidationErrorResponse errorResponse = new ValidationErrorResponse(
            "Validation error",
            errorDetails,
            "400"
        );
		return errorResponse;
	}

	public static boolean validateIdList(String idList) {

		if (idList.length() < 200 && idList.matches("^\\d+(,\\d+)*$"))
			return true;
		return false;
	}

	public static boolean validateResourceId(Integer id) {

		if (null != id && id != 0 && id > 0 && id.toString().matches("[+]?[0-9]+"))
			return true;

		return false;
	}
	
}
