package fr.gatien.crafti.ink.optifine.cit;

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import fr.gatien.crafti.ink.slot.SlotType;

final class CitSlotRegistry {

	private final ConcurrentMap<Integer, Object> itemRulesBySlot = new ConcurrentHashMap<>();
	private final ConcurrentMap<Integer, Object> armorRulesBySlot = new ConcurrentHashMap<>();

	void put(SlotType type, int slotIndex, Object rule) {
		ConcurrentMap<Integer, Object> map = mapFor(type);
		if (map == null) return;
		map.put(slotIndex, rule);
	}

	void putIfAbsent(SlotType type, int slotIndex, Object rule) {
		ConcurrentMap<Integer, Object> map = mapFor(type);
		if (map == null) return;
		map.putIfAbsent(slotIndex, rule);
	}

	Object get(SlotType type, int slotIndex) {
		ConcurrentMap<Integer, Object> map = mapFor(type);
		return map == null ? null : map.get(slotIndex);
	}

	void clear() {
		itemRulesBySlot.clear();
		armorRulesBySlot.clear();
	}

	int size(SlotType type) {
		ConcurrentMap<Integer, Object> map = mapFor(type);
		return map == null ? 0 : map.size();
	}

	Set<Integer> keySet(SlotType type) {
		ConcurrentMap<Integer, Object> map = mapFor(type);
		return map == null ? Collections.<Integer>emptySet() : map.keySet();
	}

	boolean hasType(SlotType type) {
		return mapFor(type) != null;
	}

	boolean bothEmpty() {
		return itemRulesBySlot.isEmpty() && armorRulesBySlot.isEmpty();
	}

	ConcurrentMap<Integer, Object> mapFor(SlotType type) {
		if (type == null) return null;
		switch (type) {
			case ITEM:
				return itemRulesBySlot;
			case ARMOR:
				return armorRulesBySlot;
			default:
				return null;
		}
	}
}
