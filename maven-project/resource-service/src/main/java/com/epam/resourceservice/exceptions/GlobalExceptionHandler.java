package com.epam.resourceservice.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleResourceNotFound(ResourceNotFoundException ex) {
    	ErrorResponse errorResponse = new ErrorResponse(ex.getMessage(), "404");
    	return new ResponseEntity<>(errorResponse, HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<ErrorResponse> handleInvalidMP3(BadRequestException ex) {
    	ErrorResponse errorResponse = new ErrorResponse(ex.getMessage(), "400");
    	return new ResponseEntity<>(errorResponse, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericException(Exception ex) {
    	ErrorResponse errorResponse = new ErrorResponse("An error occurred on the server.", "500");
    	return new ResponseEntity<>(errorResponse, HttpStatus.INTERNAL_SERVER_ERROR);
    }
    
    @ExceptionHandler(MethodArgumentTypeMisMatchException.class)
    public ResponseEntity<ErrorResponse> handleMethodArgumentTypeMisMatchException(MethodArgumentTypeMisMatchException ex) {
    	ErrorResponse errorResponse = new ErrorResponse("The provided ID is invalid (e.g., contains letters, decimals, is negative, or zero).", "400");
    	return new ResponseEntity<>(errorResponse, HttpStatus.BAD_REQUEST);
    }
}

