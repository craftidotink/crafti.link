package fr.gatien.crafti.ink.slot;

public final class SlotRef {

	private final SlotType type;
	private final int index;

	public SlotRef(SlotType type, int index) {
		this.type = type;
		this.index = index;
	}

	public SlotType type() {
		return type;
	}

	public int index() {
		return index;
	}
}
