package com.epam.resourceservice.util;

public class ResourceServiceUtil {

	private static final byte[] MP3_VALID_SIGNATURE = { (byte) 0xFF, (byte) 0xFB, (byte) 0xF3, (byte) 0xF2 };

	public static String formatTime(String input) {

		double timeInMinutes = Double.parseDouble(input);

		// Extract minutes (integer part)
		int minutes = (int) timeInMinutes;

		double fractionalPart = timeInMinutes - minutes;
		int fractionPart = (int) Math.round(fractionalPart * 100); // Round the seconds

		int seconds = fractionPart - 60;

		if (seconds > 0) {
			minutes += 1;
		}

		return String.format("%02d:%02d", minutes, seconds);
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

	public static boolean validateInputFile(byte[] fileData) {

		if (fileData == null || fileData.length < 10) { // Ensure file is at least 10 bytes
	        return false;
	    }
	 
	    // Check for standard MP3 frame headers
	    boolean isMp3Frame = (fileData[0] == MP3_VALID_SIGNATURE[0]) &&
	                         (fileData[1] == MP3_VALID_SIGNATURE[1] || fileData[1] == MP3_VALID_SIGNATURE[2] || fileData[1] == MP3_VALID_SIGNATURE[3]);
	 
	    // Check for ID3 tag (which can be present at the start of an MP3 file)
	    boolean hasId3Tag = (fileData[0] == 'I' && fileData[1] == 'D' && fileData[2] == '3');
	 
	    return isMp3Frame || hasId3Tag; 
	}
}
