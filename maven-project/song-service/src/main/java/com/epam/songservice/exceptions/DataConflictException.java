package com.epam.songservice.exceptions;

public class DataConflictException extends RuntimeException{

	private static final long serialVersionUID = 1L;

	public DataConflictException(String msg) {
		super(msg);
	}

}
