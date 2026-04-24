package fr.gatien.crafti.ink.optifine.cit;

import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import fr.gatien.crafti.ink.core.ModLogger;
import fr.gatien.crafti.ink.slot.SlotType;

final class CitDiagnostics {

	private final CitClassResolver resolver;
	private final CitSlotRegistry registry;

	CitDiagnostics(CitClassResolver resolver, CitSlotRegistry registry) {
		this.resolver = resolver;
		this.registry = registry;
	}

	void logIntrospection() {
		List<String> fieldNames = new ArrayList<>();
		for (Field f : resolver.ruleTableFields()) fieldNames.add(f.getName() + ":" + f.getType().getSimpleName());
		ModLogger.get().info(
				"OptiFine CIT detected (items={}, props={}); tables={}; ctor params={}; pathField={}",
				resolver.customItemsClass().getName(),
				resolver.customItemPropertiesClass().getName(),
				fieldNames,
				Arrays.toString(resolver.propertiesConstructor().getParameterTypes()),
				resolver.pathField() != null ? resolver.pathField().getName() : "<none>");
		List<String> ipMethods = new ArrayList<>();
		for (Method m : resolver.customItemPropertiesClass().getDeclaredMethods()) {
			if (Modifier.isStatic(m.getModifiers())) continue;
			String params = Arrays.toString(m.getParameterTypes());
			ipMethods.add(m.getName() + params);
		}
		ModLogger.get().info("CustomItemProperties instance methods: {}", ipMethods);
	}

	void dumpSampleRuleFields() {
		Object sample = registry.get(SlotType.ITEM, 0);
		if (sample == null) {
			sample = firstValue(SlotType.ITEM);
		}
		if (sample == null) {
			sample = firstValue(SlotType.ARMOR);
		}
		if (sample == null) return;
		List<String> parts = new ArrayList<>();
		for (Field field : resolver.customItemPropertiesClass().getDeclaredFields()) {
			if (Modifier.isStatic(field.getModifiers())) continue;
			try {
				field.setAccessible(true);
				Object value = field.get(sample);
				parts.add(field.getName() + ":" + field.getType().getSimpleName() + "=" + shortValue(value));
			} catch (Throwable ignored) {
			}
		}
		ModLogger.get().info("CIT rule sample fields (slot {}): {}", findSlot(sample), parts);
	}

	String findSlot(Object rule) {
		for (java.util.Map.Entry<Integer, Object> entry : registry.mapFor(SlotType.ITEM).entrySet()) {
			if (entry.getValue() == rule) return SlotType.ITEM.protocolName() + ":" + entry.getKey();
		}
		for (java.util.Map.Entry<Integer, Object> entry : registry.mapFor(SlotType.ARMOR).entrySet()) {
			if (entry.getValue() == rule) return SlotType.ARMOR.protocolName() + ":" + entry.getKey();
		}
		return "<unknown>";
	}

	private Object firstValue(SlotType type) {
		java.util.concurrent.ConcurrentMap<Integer, Object> map = registry.mapFor(type);
		if (map == null) return null;
		for (Object candidate : map.values()) {
			return candidate;
		}
		return null;
	}

	static String shortValue(Object value) {
		if (value == null) return "null";
		if (value instanceof String) return "\"" + truncate((String) value, 80) + "\"";
		if (value.getClass().isArray()) {
			int len = Array.getLength(value);
			return value.getClass().getComponentType().getSimpleName() + "[" + len + "]";
		}
		String s = value.toString();
		return truncate(s, 80);
	}

	static String truncate(String s, int max) {
		if (s == null) return "null";
		return s.length() <= max ? s : s.substring(0, max) + "…";
	}
}
