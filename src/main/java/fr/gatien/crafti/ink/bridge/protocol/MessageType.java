package fr.gatien.crafti.ink.bridge.protocol;

public enum MessageType {

	INIT_PACK("init_pack"),
	PUSH_FILES("push_files"),
	REMOVE_FILES("remove_files"),
	PUSH_TEXTURE_PIXELS("push_texture_pixels"),
	PUSH_TEXTURE_RAW_PIXELS("push_texture_raw_pixels"),
	PUSH_MODEL_TRANSFORM("push_model_transform"),
	PUSH_CIT_RULE("push_cit_rule"),
	RESTORE_VANILLA_TEXTURE("restore_vanilla_texture"),
	WIPE_PACK("wipe_pack"),
	RELOAD("reload"),
	ACK("ack"),
	READY("ready"),
	ITEM_SHARE("item_share");

	private final String wire;

	MessageType(String wire) {
		this.wire = wire;
	}

	public String wire() {
		return wire;
	}

	public static MessageType fromWire(String wire) {
		if (wire == null) return null;
		for (MessageType type : values()) {
			if (type.wire.equals(wire)) return type;
		}
		return null;
	}
}
