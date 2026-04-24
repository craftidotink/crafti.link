package fr.gatien.crafti.ink.bridge.handler;

import com.google.gson.JsonObject;
import fr.gatien.crafti.ink.bridge.protocol.AckResponder;

public interface IMessageHandler {

	void handle(JsonObject message, AckResponder ack);
}
