package fr.gatien.crafti.ink.slot;

public enum SlotType {

	ITEM("item"),
	ARMOR("armor");

	private final String protocolName;

	SlotType(String protocolName) {
		this.protocolName = protocolName;
	}

	public String protocolName() {
		return protocolName;
	}

	public static SlotType fromProtocolName(String name) {
		if (name == null) return null;
		for (SlotType type : values()) {
			if (type.protocolName.equalsIgnoreCase(name)) return type;
		}
		return null;
	}
}
