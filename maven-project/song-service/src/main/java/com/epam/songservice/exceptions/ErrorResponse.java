package com.epam.songservice.exceptions;

public class ErrorResponse {

	private String errorMessage;
	private String errorCode;

	public ErrorResponse(String errorMessage, String errorCode) {
		this.errorMessage = errorMessage;
		this.errorCode = errorCode;
	}

	public String getErrorMessage() {
		return errorMessage;
	}
	
	public String getErrorCode() {
		return errorCode;
	}
}
