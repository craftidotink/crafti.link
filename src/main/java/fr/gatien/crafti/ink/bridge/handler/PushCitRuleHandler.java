package fr.gatien.crafti.ink.bridge.handler;

import com.google.gson.JsonObject;
import fr.gatien.crafti.ink.bridge.protocol.AckResponder;
import fr.gatien.crafti.ink.bridge.protocol.JsonFields;
import fr.gatien.crafti.ink.core.ModLogger;
import fr.gatien.crafti.ink.optifine.cit.CitInjector;
import fr.gatien.crafti.ink.slot.SlotType;

public final class PushCitRuleHandler implements IMessageHandler {

	private final CitInjector citInjector;

	public PushCitRuleHandler(CitInjector citInjector) {
		this.citInjector = citInjector;
	}

	@Override
	public void handle(JsonObject message, AckResponder ack) {
		String slotTypeStr = JsonFields.string(message, "slotType");
		Integer slotIndex = JsonFields.integer(message, "slotIndex");
		String propertiesContent = JsonFields.string(message, "propertiesContent");
		if (slotTypeStr == null || slotTypeStr.isEmpty()) {
			ModLogger.get().error("push_cit_rule missing 'slotType' (slotIndex={}, id={})", slotIndex, ack.idOrNull());
			ack.error("push_cit_rule missing 'slotType'");
			return;
		}
		SlotType slotType = SlotType.fromProtocolName(slotTypeStr);
		if (slotType == null) {
			ModLogger.get().error("push_cit_rule has invalid 'slotType'='{}' (expected 'item' or 'armor')", slotTypeStr);
			ack.error("push_cit_rule invalid 'slotType': " + slotTypeStr);
			return;
		}
		if (slotIndex == null || propertiesContent == null) {
			ack.error("push_cit_rule missing fields");
			return;
		}

		final int idx = slotIndex;
		citInjector.applyRule(slotType, idx, propertiesContent, (ok, error) -> {
			if (!ack.hasId()) {
				if (!ok) ModLogger.get().warn("CIT rule injection failed for {}:{}: {}", slotTypeStr, idx, error);
				return;
			}
			if (ok) ack.ok();
			else ack.error(error);
		});
	}
}
