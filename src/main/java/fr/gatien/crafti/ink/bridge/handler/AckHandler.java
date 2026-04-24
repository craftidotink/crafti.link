package fr.gatien.crafti.ink.bridge.handler;

import com.google.gson.JsonObject;
import fr.gatien.crafti.ink.bridge.BridgeService;
import fr.gatien.crafti.ink.bridge.protocol.AckResponder;

public final class AckHandler implements IMessageHandler {

	private final BridgeService bridge;

	public AckHandler(BridgeService bridge) {
		this.bridge = bridge;
	}

	@Override
	public void handle(JsonObject message, AckResponder ack) {
		bridge.onResponseReceived(message.toString());
	}
}
