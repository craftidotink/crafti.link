package fr.gatien.crafti.ink.update;

import fr.gatien.crafti.ink.core.ModLogger;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

// can't overwrite our own jar while the JVM is still running, so we spawn a
// tiny detached java process that waits for us to exit then swaps the files.
// classpath is a copy in java.io.tmpdir
// using the pending jar in mods/ would let the JVM still have a lock on it on windows.
public final class UpdateShutdownHook {

	public static void register(File currentJar, Path pendingJar, String tempFileName) {
		File workDir = currentJar.getParentFile();
		String currentPath = currentJar.getAbsolutePath();
		String pendingPath = pendingJar.toAbsolutePath().toString();

		Runtime.getRuntime().addShutdownHook(new Thread(() -> {
			try {
				File tempJar = copyToTemp(pendingJar, tempFileName);
				if (tempJar == null) return;
				String javaBin = System.getProperty("java.home")
						+ File.separator + "bin"
						+ File.separator + "java";
				String tempJarPath = tempJar.getAbsolutePath();

				boolean isWindows = System.getProperty("os.name", "").toLowerCase().startsWith("windows");
				if (isWindows) {
					// 'start /b' detaches so our shutdown doesn't kill it w/ us
					String cmd = "start /b \"\" \"" + javaBin + "\" -cp \"" + escapeCmdArg(tempJarPath) + "\" "
							+ "fr.gatien.crafti.ink.update.UpdateApplier "
							+ "\"" + escapeCmdArg(currentPath) + "\" "
							+ "\"" + escapeCmdArg(pendingPath) + "\"";
					ProcessBuilder pb = new ProcessBuilder("cmd", "/c", cmd);
					pb.directory(workDir);
					pb.start();
				} else {
					ProcessBuilder pb = new ProcessBuilder(
							javaBin,
							"-cp", tempJarPath,
							"fr.gatien.crafti.ink.update.UpdateApplier",
							currentPath,
							pendingPath
					);
					pb.directory(workDir);
					pb.start();
				}
			} catch (Exception e) {
				ModLogger.get().error("Failed to launch updater: {}", e.getMessage());
			}
		}, "crafti.ink.update.applier"));
	}

	private static File copyToTemp(Path pendingJar, String tempFileName) {
		try {
			String tmpDir = System.getProperty("java.io.tmpdir", "");
			File dest = new File(tmpDir, tempFileName);
			Files.copy(pendingJar, dest.toPath(), StandardCopyOption.REPLACE_EXISTING);
			return dest;
		} catch (IOException e) {
			return null;
		}
	}

	private static String escapeCmdArg(String s) {
		return s.replace("\"", "\"\"");
	}

	private UpdateShutdownHook() {}
}
