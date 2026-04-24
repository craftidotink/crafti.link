package fr.gatien.crafti.ink.livepack;

import java.io.File;
import java.nio.file.Path;

public final class PathSafety {

	private PathSafety() {}

	// paranoid check - reject anything that even looks like ../, abs path, or windows drive
	public static Path resolveSafe(File packFolder, String relative) {
		if (relative == null || relative.isEmpty()) return null;
		if (relative.contains("..")) return null;
		if (relative.startsWith("/") || relative.startsWith("\\")) return null;
		if (relative.length() >= 2 && relative.charAt(1) == ':') return null;
		Path base = packFolder.toPath().toAbsolutePath().normalize();
		Path resolved = base.resolve(relative).normalize();
		if (!resolved.startsWith(base)) return null;
		return resolved;
	}
}
