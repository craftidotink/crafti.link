package fr.gatien.crafti.ink.update;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

public class UpdateApplier {

	// poll for up to 30s
	// gives MC plenty of time to actually release the jar lock
	private static final int maxAttempts = 60;
	private static final int retryDelayMs = 500;

	public static void main(String[] args) {
		if (args.length != 2) {
			System.err.println("[crafti.ink] Usage: UpdateApplier <current-jar> <pending-jar>");
			System.exit(1);
		}

		Path currentJar = Paths.get(args[0]).toAbsolutePath().normalize();
		Path pendingJar = Paths.get(args[1]).toAbsolutePath().normalize();
		Path backup = currentJar.resolveSibling(".crafti.ink.old.jar");

		IOException lastError = null;

		for (int attempt = 1; attempt <= maxAttempts; attempt++) {
			try {
				Thread.sleep(retryDelayMs);
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
				break;
			}

			try {
				if (!Files.exists(pendingJar)) {
					lastError = new IOException("pending JAR missing: " + pendingJar);
					continue;
				}

				Files.move(currentJar, backup, StandardCopyOption.REPLACE_EXISTING);
				Files.move(pendingJar, currentJar, StandardCopyOption.REPLACE_EXISTING);
				Files.deleteIfExists(backup);

				System.exit(0);
			} catch (IOException e) {
				lastError = e;
			}
		}

		if (lastError != null) {
			System.err.println("[crafti.ink] Update failed: " + lastError.getMessage());
		}
		try {
			Files.deleteIfExists(backup);
		} catch (IOException ignored) {}
		System.exit(1);
	}
}
