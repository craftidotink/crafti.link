package fr.gatien.crafti.ink.update;

import fr.gatien.crafti.ink.core.ModLogger;

import java.io.File;
import java.io.IOException;

public final class ModJarResolver {

	public static File resolveReal(File sourceFile) {
		File resolved = sourceFile;
		try {
			resolved = sourceFile.toPath().toRealPath().toFile();
		} catch (IOException e) {
			try {
				resolved = sourceFile.getCanonicalFile();
			} catch (IOException e2) {
				ModLogger.get().warn("Could not resolve real mod path, using original: {}", e2.getMessage());
			}
		}
		return resolved;
	}

	private ModJarResolver() {}
}
