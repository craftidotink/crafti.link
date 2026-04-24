package fr.gatien.crafti.ink.livepack;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import net.minecraft.client.Minecraft;
import fr.gatien.crafti.ink.common.MainThread;
import fr.gatien.crafti.ink.core.ModLogger;
import fr.gatien.crafti.ink.ui.toast.Toast;
import fr.gatien.crafti.ink.ui.toast.ToastService;

public final class LivePackService {

	private final File packFolder;
	private final PackFolderRepository repository;
	private final PackBootstrapScrubber scrubber;
	private final ResourcePackRegistrar registrar;
	private final RefreshScheduler scheduler;

	public LivePackService(String folderName) {
		File mcDataDir = Minecraft.getMinecraft().mcDataDir;
		this.packFolder = new File(mcDataDir, "resourcepacks/" + folderName);
		this.repository = new PackFolderRepository(this.packFolder);
		this.scrubber = new PackBootstrapScrubber(mcDataDir, this.packFolder);
		this.registrar = new ResourcePackRegistrar(this.packFolder);
		this.scheduler = new RefreshScheduler(this.registrar, this.repository);
		// in case last session crashed before the shutdown hook fired
		cleanupFromDisk();
	}

	public File getPackFolder() {
		return packFolder;
	}

	public void shutdown() {
		scheduler.shutdown();
	}

	// safe from a JVM shutdown hook: no MC api touched
	public void cleanupFromDisk() {
		scrubber.cleanupFromDisk();
	}

	public void wipePackContents() {
		repository.wipeContents();
	}

	public void initPack(String mcmeta, String coverPngBase64, Runnable onComplete) throws IOException {
		repository.ensureFolderExists();

		boolean mcmetaChanged = repository.writeMcmeta(mcmeta);
		if (coverPngBase64 != null && !coverPngBase64.isEmpty()) {
			repository.writeCover(coverPngBase64);
		}

		MainThread.run(() -> {
			boolean newlyEnabled = registrar.ensurePackEnabled();
			if (newlyEnabled) {
				ToastService.show(Toast.Type.SUCCESS, "crafti.ink live pack enabled.", 4000);
			}
			// no refresh here: pushFiles follows right after and handles it.
			// otherwise we'd do two back-to-back refreshes for no reason
			ModLogger.get().info("init_pack handled (newlyEnabled={}, mcmetaChanged={}); refresh deferred to pushFiles",
					newlyEnabled, mcmetaChanged);
			if (onComplete != null) onComplete.run();
		});
	}

	public void pushFiles(List<FileEntry> files, boolean requireReload, String reloadLabel, Runnable onComplete) throws IOException {
		repository.ensureFolderExists();
		int written = 0;
		List<String> samples = new ArrayList<>();
		for (FileEntry entry : files) {
			Path target = PathSafety.resolveSafe(packFolder, entry.path);
			if (target == null) {
				ModLogger.get().warn("Rejected unsafe file path: {}", entry.path);
				continue;
			}
			repository.writeAtomic(target, Base64.getDecoder().decode(entry.contentBase64));
			written++;
			if (samples.size() < 6) samples.add(entry.path);
		}
		ModLogger.get().info("pushFiles wrote {} files to {} (requireReload={}); samples: {}",
				written, packFolder, requireReload, samples);
		// force one refresh after MC restart even if editor says it doesnt need to
		// otherwise optifine never reloads and items show up as placeholders in-game
		boolean shouldRefresh = requireReload || !scheduler.hasRefreshedSinceStartup();
		if (shouldRefresh) {
			if (!requireReload) {
				ModLogger.get().info("pushFiles forcing first-startup refresh (refreshedSinceStartup=false)");
			}
			// label has to be set BEFORE schedule() so runRefresh picks it up under the lock
			if (reloadLabel != null && !reloadLabel.isEmpty()) {
				scheduler.setPendingReloadLabel(reloadLabel);
			}
			scheduler.schedule(onComplete);
		} else if (onComplete != null) {
			onComplete.run();
		}
	}

	public void removeFiles(List<String> paths, boolean requireReload, Runnable onComplete) throws IOException {
		for (String path : paths) {
			Path target = PathSafety.resolveSafe(packFolder, path);
			if (target == null) {
				ModLogger.get().warn("Rejected unsafe file path for removal: {}", path);
				continue;
			}
			Files.deleteIfExists(target);
		}
		if (requireReload) {
			scheduler.schedule(onComplete);
		} else if (onComplete != null) {
			onComplete.run();
		}
	}

	public void requestReload(Runnable onComplete) {
		scheduler.schedule(onComplete);
	}

	public void setAfterRefreshHook(Runnable hook) {
		scheduler.setAfterRefreshHook(hook);
	}
}
