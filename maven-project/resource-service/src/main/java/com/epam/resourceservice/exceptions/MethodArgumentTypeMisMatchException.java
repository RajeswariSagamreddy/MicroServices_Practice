package com.epam.resourceservice.exceptions;

public class MethodArgumentTypeMisMatchException extends RuntimeException{

	private static final long serialVersionUID = 1L;
	
	public MethodArgumentTypeMisMatchException(String msg){
		super(msg);
	}

}
