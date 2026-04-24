package fr.gatien.crafti.ink.slot;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class SlotLocationPattern {

	private static final Pattern HINT_PATTERN =
			Pattern.compile("(item|armor)[_-]?(\\d{1,4})", Pattern.CASE_INSENSITIVE);
	private static final Pattern LIVE_LOCATION_PATTERN =
			Pattern.compile(".*/_live/(item|armor)_(\\d+)$", Pattern.CASE_INSENSITIVE);
	private static final Pattern LIVE_MODEL_LOCATION_PATTERN =
			Pattern.compile(".*/_live/(item|armor)_(\\d+)_model$", Pattern.CASE_INSENSITIVE);

	public static final String LIVE_PATH_MARKER = "_live";

	private SlotLocationPattern() {}

	// keep the LAST match - hint strings can embed multiple item/armor tokens
	public static SlotRef scanHint(String hint) {
		if (hint == null) return null;
		Matcher m = HINT_PATTERN.matcher(hint);
		SlotRef last = null;
		while (m.find()) {
			try {
				int index = Integer.parseInt(m.group(2));
				SlotType type = "armor".equalsIgnoreCase(m.group(1)) ? SlotType.ARMOR : SlotType.ITEM;
				last = new SlotRef(type, index);
			} catch (NumberFormatException ignored) {
			}
		}
		return last;
	}

	public static SlotRef matchLiveLocation(String location) {
		if (location == null) return null;
		Matcher m = LIVE_LOCATION_PATTERN.matcher(location);
		if (!m.matches()) return null;
		try {
			int index = Integer.parseInt(m.group(2));
			SlotType type = "armor".equalsIgnoreCase(m.group(1)) ? SlotType.ARMOR : SlotType.ITEM;
			return new SlotRef(type, index);
		} catch (NumberFormatException e) {
			return null;
		}
	}

	public static SlotRef matchLiveModelLocation(String location) {
		if (location == null) return null;
		Matcher m = LIVE_MODEL_LOCATION_PATTERN.matcher(location);
		if (!m.matches()) return null;
		try {
			int index = Integer.parseInt(m.group(2));
			SlotType type = "armor".equalsIgnoreCase(m.group(1)) ? SlotType.ARMOR : SlotType.ITEM;
			return new SlotRef(type, index);
		} catch (NumberFormatException e) {
			return null;
		}
	}
}
