package fr.gatien.crafti.ink.common;

import java.util.ArrayList;
import java.util.List;

public final class Paths {

	private Paths() {}

	// collapses ./, ../, and empty segments (doesn't care about absolute vs relative)
	public static String normalize(String path) {
		if (path == null || path.isEmpty()) return path;
		String[] segments = path.split("/");
		List<String> stack = new ArrayList<>(segments.length);
		for (String seg : segments) {
			if (seg.isEmpty() || seg.equals(".")) continue;
			if (seg.equals("..")) {
				if (!stack.isEmpty()) stack.remove(stack.size() - 1);
				continue;
			}
			stack.add(seg);
		}
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < stack.size(); i++) {
			if (i > 0) sb.append('/');
			sb.append(stack.get(i));
		}
		return sb.toString();
	}
}
