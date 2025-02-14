package com.epam.resourceservice.util;

public class ResourceServiceUtil {

	private static final byte[] MP3_SIGNATURE = { (byte) 0xFF, (byte) 0xFB };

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

		if (fileData == null || fileData.length < 3) {
			return false;
		}

		return fileData[0] == MP3_SIGNATURE[0] && fileData[1] == MP3_SIGNATURE[1];
	}
}
