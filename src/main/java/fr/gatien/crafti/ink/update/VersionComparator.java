package fr.gatien.crafti.ink.update;

public final class VersionComparator {

	// "1.0" and "1.0.0" compare equal - missing parts count as 0. no semver suffix handling.
	public static boolean isNewer(String remote, String current) {
		String[] r = remote.split("\\.");
		String[] c = current.split("\\.");
		int length = Math.max(r.length, c.length);
		for (int i = 0; i < length; i++) {
			int rv = i < r.length ? Integer.parseInt(r[i]) : 0;
			int cv = i < c.length ? Integer.parseInt(c[i]) : 0;
			if (rv > cv) return true;
			if (rv < cv) return false;
		}
		return false;
	}

	private VersionComparator() {}
}
