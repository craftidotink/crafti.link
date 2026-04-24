package fr.gatien.crafti.ink.optifine.cit;

import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import fr.gatien.crafti.ink.core.ModLogger;

final class CitRuleReplacer {

	private final CitClassResolver resolver;

	CitRuleReplacer(CitClassResolver resolver) {
		this.resolver = resolver;
	}

	// identity-hash wrapper for visited - rule classes have equals() that'd flatten
	// different slots with the same fields into one "already seen" bucket
	int replaceInTables(Object oldRule, Object newRule) {
		int replacements = 0;
		Set<Object> visited = new HashSet<>();
		for (Field field : resolver.ruleTableFields()) {
			try {
				Object table = field.get(null);
				replacements += replaceInNode(table, oldRule, newRule, visited);
			} catch (Throwable t) {
				ModLogger.get().error("Failed mutating CIT table field {}", field.getName(), t);
			}
		}
		return replacements;
	}

	private int replaceInNode(Object node, Object oldRule, Object newRule, Set<Object> visited) {
		if (node == null) return 0;
		if (!visited.add(CitIdentityKey.of(node))) return 0;
		int count = 0;
		if (node.getClass().isArray()) {
			int len = Array.getLength(node);
			for (int i = 0; i < len; i++) {
				Object element = Array.get(node, i);
				if (element == null) continue;
				if (element == oldRule) {
					Array.set(node, i, newRule);
					count++;
				} else if (element.getClass().isArray()) {
					count += replaceInNode(element, oldRule, newRule, visited);
				}
			}
		}
		return count;
	}

	void registerMissingItemAssociations(Object oldRule, Object newRule) {
		int[] oldItems = readItemIds(oldRule);
		int[] newItems = readItemIds(newRule);
		if (newItems == null || newItems.length == 0) return;
		Set<Integer> oldSet = toSet(oldItems);
		List<Integer> missing = new ArrayList<>();
		for (int id : newItems) {
			if (!oldSet.contains(id)) missing.add(id);
		}
		if (missing.isEmpty()) return;
		for (Field field : resolver.ruleTableFields()) {
			try {
				Object table = field.get(null);
				if (!(table instanceof Object[])) continue;
				Object[] byItem = (Object[]) table;
				Object[] updated = insertRuleAtItemIds(byItem, newRule, missing);
				if (updated != null) {
					setStaticField(field, updated);
				}
			} catch (Throwable t) {
				ModLogger.get().error("Failed adding new item associations on field {}", field.getName(), t);
			}
		}
	}

	Object[] insertRuleAtItemIds(Object[] byItem, Object newRule, List<Integer> ids) {
		Class<?> componentType = byItem.getClass().getComponentType();
		if (componentType == null || !componentType.isArray()) return null;
		Class<?> innerType = componentType.getComponentType();
		if (innerType == null || !innerType.isAssignableFrom(newRule.getClass())) return null;

		int maxId = byItem.length;
		for (int id : ids) {
			if (id + 1 > maxId) maxId = id + 1;
		}

		Object[] result = byItem;
		if (maxId > byItem.length) {
			result = (Object[]) Array.newInstance(componentType, maxId);
			System.arraycopy(byItem, 0, result, 0, byItem.length);
		}

		for (int id : ids) {
			if (id < 0 || id >= result.length) continue;
			Object existing = result[id];
			if (existing == null) {
				Object fresh = Array.newInstance(innerType, 1);
				Array.set(fresh, 0, newRule);
				result[id] = fresh;
				continue;
			}
			if (arrayContainsIdentity(existing, newRule)) continue;
			int len = Array.getLength(existing);
			Object extended = Array.newInstance(innerType, len + 1);
			System.arraycopy(existing, 0, extended, 0, len);
			Array.set(extended, len, newRule);
			result[id] = extended;
		}

		return result == byItem ? null : result;
	}

	private static boolean arrayContainsIdentity(Object array, Object value) {
		int len = Array.getLength(array);
		for (int i = 0; i < len; i++) {
			if (Array.get(array, i) == value) return true;
		}
		return false;
	}

	private int[] readItemIds(Object rule) {
		try {
			Field field = resolver.customItemPropertiesClass().getDeclaredField("items");
			field.setAccessible(true);
			Object value = field.get(rule);
			if (value instanceof int[]) return (int[]) value;
		} catch (Throwable ignored) {
		}
		return null;
	}

	private static Set<Integer> toSet(int[] values) {
		Set<Integer> set = new HashSet<>();
		if (values == null) return set;
		for (int v : values) set.add(v);
		return set;
	}

	private static void setStaticField(Field field, Object value) throws IllegalAccessException {
		field.setAccessible(true);
		field.set(null, value);
	}
}
