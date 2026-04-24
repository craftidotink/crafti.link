package fr.gatien.crafti.ink.common;

import java.util.Base64;

public final class Base64s {

	private Base64s() {}

	public static byte[] tryDecode(String base64) {
		if (base64 == null) return null;
		try {
			return Base64.getDecoder().decode(base64);
		} catch (IllegalArgumentException e) {
			return null;
		}
	}
}
