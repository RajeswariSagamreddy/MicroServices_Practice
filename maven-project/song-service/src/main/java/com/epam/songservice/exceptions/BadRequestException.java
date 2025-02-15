package com.epam.songservice.exceptions;

public class BadRequestException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	private ValidationErrorResponse validationErrorResponse;

	public BadRequestException(ValidationErrorResponse validationErrorResponse) {
		this.validationErrorResponse = validationErrorResponse;
	}

	public BadRequestException(String msg) {
		super(msg);
	}

	public ValidationErrorResponse getValidationErrorResponse() {
		return validationErrorResponse;
	}

}
