package fr.gatien.crafti.ink.bridge.protocol;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;
import fr.gatien.crafti.ink.bridge.handler.IMessageHandler;
import fr.gatien.crafti.ink.core.ModLogger;

public final class MessageRouter {

	private final Map<MessageType, IMessageHandler> handlers = new EnumMap<>(MessageType.class);
	private final Consumer<String> legacyFallback;
	private final AckResponder.ISink ackSink;

	public MessageRouter(AckResponder.ISink ackSink, Consumer<String> legacyFallback) {
		this.ackSink = ackSink;
		this.legacyFallback = legacyFallback;
	}

	public void register(MessageType type, IMessageHandler handler) {
		handlers.put(type, handler);
	}

	public void dispatch(String frame) {
		if (frame == null || frame.isEmpty()) return;

		JsonObject obj;
		try {
			obj = new JsonParser().parse(frame).getAsJsonObject();
		} catch (Exception e) {
			ModLogger.get().warn("Failed to parse incoming WebSocket frame: {}", e.getMessage());
			return;
		}

		String wireType = JsonFields.typeOf(obj);
		if (wireType == null) {
			if (legacyFallback != null) legacyFallback.accept(frame);
			return;
		}

		MessageType type = MessageType.fromWire(wireType);
		if (type == null) {
			ModLogger.get().warn("Unknown message type: {}", wireType);
			return;
		}

		IMessageHandler handler = handlers.get(type);
		if (handler == null) {
			ModLogger.get().warn("Unknown message type: {}", wireType);
			return;
		}

		AckResponder ack = new AckResponder(ackSink, JsonFields.idOf(obj));
		try {
			handler.handle(obj, ack);
		} catch (Throwable t) {
			ModLogger.get().error("Handler for type '{}' threw", wireType, t);
		}
	}
}
