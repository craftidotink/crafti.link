package fr.gatien.crafti.ink.optifine.cit;

import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import fr.gatien.crafti.ink.core.ModLogger;
import fr.gatien.crafti.ink.optifine.reflect.FieldAccess;
import fr.gatien.crafti.ink.slot.SlotLocationPattern;
import fr.gatien.crafti.ink.slot.SlotRef;

final class CitSlotScanner {

	private final CitClassResolver resolver;
	private final CitSlotRegistry registry;
	private final CitDiagnostics diagnostics;

	CitSlotScanner(CitClassResolver resolver, CitSlotRegistry registry, CitDiagnostics diagnostics) {
		this.resolver = resolver;
		this.registry = registry;
		this.diagnostics = diagnostics;
	}

	// walks every CIT rule table and picks out rules whose path/name hints
	// contain the _live marker. last matching item_NNN / armor_NNN token wins.
	void rebuildSlotIndex() {
		if (!resolver.introspectionComplete()) return;
		registry.clear();
		Set<Object> visited = new HashSet<>();
		ScanStats stats = new ScanStats();
		for (Field field : resolver.ruleTableFields()) {
			try {
				Object table = field.get(null);
				walkForSlots(table, visited, stats);
			} catch (Throwable t) {
				ModLogger.get().error("Failed reading CIT table field {}", field.getName(), t);
			}
		}
		ModLogger.get().info(
				"CIT slot index rebuilt: items={}, armors={}; {} rules scanned; marker hits={} (unmatched={})",
				registry.size(fr.gatien.crafti.ink.slot.SlotType.ITEM),
				registry.size(fr.gatien.crafti.ink.slot.SlotType.ARMOR),
				stats.totalRules, stats.markerHits, stats.markerUnmatched.size());
		if (!stats.sampleRules.isEmpty()) {
			ModLogger.get().info("CIT scan samples (path|name): {}", stats.sampleRules);
		}
		if (!stats.markerUnmatched.isEmpty()) {
			ModLogger.get().warn("CIT rules with _live marker but no slot index extracted: {}", stats.markerUnmatched);
		}
		diagnostics.dumpSampleRuleFields();
	}

	private void walkForSlots(Object node, Set<Object> visited, ScanStats stats) {
		if (node == null) return;
		if (!visited.add(CitIdentityKey.of(node))) return;
		if (node.getClass().isArray()) {
			int len = Array.getLength(node);
			for (int i = 0; i < len; i++) {
				Object element = Array.get(node, i);
				if (element == null) continue;
				if (resolver.customItemPropertiesClass().isInstance(element)) {
					registerSlotIfMatching(element, stats);
				} else if (element.getClass().isArray()) {
					walkForSlots(element, visited, stats);
				}
			}
			return;
		}
		if (node instanceof Iterable<?>) {
			for (Object element : (Iterable<?>) node) {
				if (element == null) continue;
				if (resolver.customItemPropertiesClass().isInstance(element)) {
					registerSlotIfMatching(element, stats);
				} else if (element.getClass().isArray() || element instanceof Iterable<?>) {
					walkForSlots(element, visited, stats);
				}
			}
		}
	}

	private void registerSlotIfMatching(Object rule, ScanStats stats) {
		stats.totalRules++;
		String pathHint = readPath(rule);
		String nameHint = FieldAccess.readString(rule, "name");
		if (stats.sampleRules.size() < 8) {
			stats.sampleRules.add((pathHint != null ? pathHint : "<null>") + "|" + (nameHint != null ? nameHint : "<null>"));
		}
		boolean markerHit = false;
		SlotRef lastMatch = null;
		for (String hint : new String[]{pathHint, nameHint}) {
			if (hint == null) continue;
			String lower = hint.toLowerCase(Locale.ROOT).replace('\\', '/');
			if (lower.contains(SlotLocationPattern.LIVE_PATH_MARKER)) markerHit = true;
			SlotRef match = SlotLocationPattern.scanHint(lower);
			if (match != null) lastMatch = match;
		}
		if (markerHit) {
			stats.markerHits++;
			if (lastMatch != null) {
				registry.putIfAbsent(lastMatch.type(), lastMatch.index(), rule);
			} else if (stats.markerUnmatched.size() < 8) {
				stats.markerUnmatched.add((pathHint != null ? pathHint : "<null>") + "|" + (nameHint != null ? nameHint : "<null>"));
			}
		}
	}

	String readPath(Object rule) {
		if (resolver.pathField() != null) {
			try {
				Object value = resolver.pathField().get(rule);
				if (value instanceof String) return (String) value;
			} catch (Throwable ignored) {
			}
		}
		for (String candidate : new String[]{"basePath", "path"}) {
			String value = FieldAccess.readString(rule, candidate);
			if (value != null) return value;
		}
		return null;
	}

	static final class ScanStats {
		int totalRules = 0;
		int markerHits = 0;
		final List<String> sampleRules = new ArrayList<>();
		final List<String> markerUnmatched = new ArrayList<>();
	}
}
