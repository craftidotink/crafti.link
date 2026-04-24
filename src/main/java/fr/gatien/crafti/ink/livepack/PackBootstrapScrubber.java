package fr.gatien.crafti.ink.livepack;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

// pure FS teardown - safe from the JVM shutdown hook where the game thread may
// already be dead. everything here is best-effort on purpose.
public final class PackBootstrapScrubber {

	private final File mcDataDir;
	private final File packFolder;

	public PackBootstrapScrubber(File mcDataDir, File packFolder) {
		this.mcDataDir = mcDataDir;
		this.packFolder = packFolder;
	}

	public void cleanupFromDisk() {
		scrubOptionsTxt();
		deletePackFolder();
	}

	private void scrubOptionsTxt() {
		if (mcDataDir == null) return;
		File optionsFile = new File(mcDataDir, "options.txt");
		if (!optionsFile.isFile()) return;

		String packName = packFolder.getName();
		try {
			List<String> lines = Files.readAllLines(optionsFile.toPath(), StandardCharsets.UTF_8);
			boolean modified = false;
			for (int i = 0; i < lines.size(); i++) {
				String original = lines.get(i);
				String scrubbed = scrubResourcePackLine(original, packName);
				if (!scrubbed.equals(original)) {
					lines.set(i, scrubbed);
					modified = true;
				}
			}
			if (modified) {
				Files.write(optionsFile.toPath(), lines, StandardCharsets.UTF_8);
			}
		} catch (Throwable ignored) {
			// dont throw from shutdown / ctor
		}
	}

	private static String scrubResourcePackLine(String line, String packName) {
		if (!line.startsWith("resourcePacks:") && !line.startsWith("incompatibleResourcePacks:")) {
			return line;
		}
		int colon = line.indexOf(':');
		if (colon < 0) return line;
		String key = line.substring(0, colon + 1);
		String json = line.substring(colon + 1);
		try {
			JsonElement parsed = new JsonParser().parse(json);
			if (!parsed.isJsonArray()) return line;
			JsonArray filtered = new JsonArray();
			boolean removed = false;
			for (JsonElement el : parsed.getAsJsonArray()) {
				if (el.isJsonPrimitive() && packName.equals(el.getAsString())) {
					removed = true;
					continue;
				}
				filtered.add(el);
			}
			if (!removed) return line;
			return key + filtered.toString();
		} catch (Throwable t) {
			return line;
		}
	}

	private void deletePackFolder() {
		if (!packFolder.exists()) return;
		Path root = packFolder.toPath();
		try (Stream<Path> walk = Files.walk(root)) {
			walk.sorted(Comparator.reverseOrder()).forEach(p -> {
				try {
					Files.deleteIfExists(p);
				} catch (Throwable ignored) {
				}
			});
		} catch (Throwable ignored) {
		}
	}
}
