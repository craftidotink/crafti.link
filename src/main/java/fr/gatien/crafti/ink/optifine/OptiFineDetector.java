package fr.gatien.crafti.ink.optifine;

public final class OptiFineDetector {

	private OptiFineDetector() {}

	public static boolean isPresent() {
		// older OF had it at root, newer builds moved it into net.optifine
		if (classExists("Config")) return true;
		return classExists("net.optifine.Config");
	}

	private static boolean classExists(String name) {
		try {
			Class.forName(name, false, OptiFineDetector.class.getClassLoader());
			return true;
		} catch (Throwable t) {
			return false;
		}
	}
}
