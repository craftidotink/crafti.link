package fr.gatien.crafti.ink.update;

import fr.gatien.crafti.ink.core.ModLogger;

import java.io.File;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public final class UpdateDownloader {

	public static Path download(File currentJar, String downloadUrl, String userAgent, String tempFileName) {
		try {
			File modsDir = currentJar.getParentFile();
			if (modsDir == null) return null;
			Path pendingJar = modsDir.toPath().resolve(tempFileName);

			HttpURLConnection conn = (HttpURLConnection) new URL(downloadUrl).openConnection();
			conn.setRequestProperty("User-Agent", userAgent);
			conn.setConnectTimeout(10000);
			conn.setReadTimeout(30000);

			try (InputStream in = conn.getInputStream()) {
				Files.copy(in, pendingJar, StandardCopyOption.REPLACE_EXISTING);
			}
			conn.disconnect();

			return pendingJar;
		} catch (Exception e) {
			ModLogger.get().warn("Update download failed: {} ({})", e.getMessage(), e.getClass().getSimpleName());
			return null;
		}
	}

	private UpdateDownloader() {}
}
