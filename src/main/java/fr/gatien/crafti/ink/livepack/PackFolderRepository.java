package fr.gatien.crafti.ink.livepack;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Base64;
import java.util.Comparator;
import java.util.stream.Stream;
import fr.gatien.crafti.ink.core.ModLogger;

public final class PackFolderRepository {

	private final File packFolder;

	public PackFolderRepository(File packFolder) {
		this.packFolder = packFolder;
	}

	public File getPackFolder() {
		return packFolder;
	}

	public void ensureFolderExists() throws IOException {
		if (!packFolder.exists()) {
			if (!packFolder.mkdirs()) {
				throw new IOException("Cannot create pack folder: " + packFolder);
			}
		} else if (!packFolder.isDirectory()) {
			throw new IOException("Pack path exists and is not a directory: " + packFolder);
		}
	}

	public boolean writeMcmeta(String mcmeta) throws IOException {
		File file = new File(packFolder, "pack.mcmeta");
		String current = file.isFile()
				? new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8)
				: "";
		if (mcmeta.equals(current)) {
			return false;
		}
		writeAtomic(file.toPath(), mcmeta.getBytes(StandardCharsets.UTF_8));
		return true;
	}

	public void writeCover(String base64) throws IOException {
		byte[] bytes = Base64.getDecoder().decode(base64);
		writeAtomic(new File(packFolder, "pack.png").toPath(), bytes);
	}

	public void writeAtomic(Path target, byte[] data) throws IOException {
		writeAtomicStatic(target, data);
	}

	public void deleteFolder() {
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

	public void wipeContents() {
		if (!packFolder.exists()) return;
		Path root = packFolder.toPath();
		try (Stream<Path> walk = Files.walk(root)) {
			walk.sorted(Comparator.reverseOrder())
					.filter(p -> !p.equals(root))
					.forEach(p -> {
						try {
							Files.deleteIfExists(p);
						} catch (Throwable ignored) {
						}
					});
		} catch (Throwable t) {
			ModLogger.get().warn("wipePackContents failed: {}", t.toString());
		}
	}

	public long countFiles(String suffix) {
		if (!packFolder.isDirectory()) return -1L;
		try {
			return Files.walk(packFolder.toPath())
					.filter(p -> p.toString().toLowerCase().endsWith(suffix.toLowerCase()))
					.count();
		} catch (Throwable t) {
			return -1L;
		}
	}

	private static void writeAtomicStatic(Path target, byte[] data) throws IOException {
		Path parent = target.getParent();
		if (parent != null) Files.createDirectories(parent);
		Path tmp = target.resolveSibling(target.getFileName().toString() + ".tmp");
		Files.write(tmp, data);
		try {
			Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} catch (AtomicMoveNotSupportedException e) {
			Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
		}
	}
}
