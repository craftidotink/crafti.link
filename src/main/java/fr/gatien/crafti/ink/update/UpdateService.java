package fr.gatien.crafti.ink.update;

import fr.gatien.crafti.ink.core.ModLogger;
import fr.gatien.crafti.ink.ui.toast.Toast;
import fr.gatien.crafti.ink.ui.toast.ToastService;

import java.io.File;
import java.nio.file.Path;

public final class UpdateService {

	private static final String githubRepository = "craftidotink/crafti.link";
	private static final String tempUpdateJar = "crafti.ink.update.jar";

	public static void check(File modFile, String currentVersion) {
		// daemon so a hung GH call doesnt block MC shutdown
		Thread thread = new Thread(() -> doCheck(modFile, currentVersion), "crafti.ink.update.checker");
		thread.setDaemon(true);
		thread.start();
	}

	private static void doCheck(File modFile, String currentVersion) {
		try {
			String userAgent = "crafti.ink/" + currentVersion;
			GithubReleaseClient client = new GithubReleaseClient(githubRepository, userAgent);
			ReleaseInfo release = client.fetchLatest();
			if (release == null) return;

			if (!VersionComparator.isNewer(release.version, currentVersion)) return;

			if (release.jarDownloadUrl == null) {
				ModLogger.get().warn("No JAR asset in release {}", release.tagName);
				return;
			}

			ModLogger.get().info("Update available: v{} -> v{}", currentVersion, release.version);

			String downloadUserAgent = "crafti.ink/" + release.version;
			Path pendingJar = UpdateDownloader.download(modFile, release.jarDownloadUrl, downloadUserAgent, tempUpdateJar);
			if (pendingJar == null) return;

			UpdateShutdownHook.register(modFile, pendingJar, tempUpdateJar);
			ToastService.show(Toast.Type.INFO,
					"Update v" + release.version + " ready. Restart to apply.", 6000);

		} catch (Exception e) {
			ModLogger.get().warn("Update check failed: {} ({})", e.getMessage(), e.getClass().getSimpleName());
		}
	}

	private UpdateService() {}
}
