package fr.gatien.crafti.ink.bridge;

import java.util.function.Consumer;
import java.util.function.Supplier;
import fr.gatien.crafti.ink.bridge.handler.IMessageHandler;
import fr.gatien.crafti.ink.bridge.net.BridgeClientGroup;
import fr.gatien.crafti.ink.bridge.net.BridgeResponse;
import fr.gatien.crafti.ink.bridge.net.BridgeServer;
import fr.gatien.crafti.ink.bridge.net.RequestResponseRouter;
import fr.gatien.crafti.ink.bridge.protocol.AckResponder;
import fr.gatien.crafti.ink.bridge.protocol.MessageRouter;
import fr.gatien.crafti.ink.bridge.protocol.MessageType;
import fr.gatien.crafti.ink.bridge.protocol.Messages;

public final class BridgeService implements AckResponder.ISink {

	private final BridgeClientGroup clientGroup;
	private final RequestResponseRouter responseRouter;
	private final MessageRouter messageRouter;
	private final BridgeServer server;

	private volatile Supplier<String> readyMessageProvider;

	public BridgeService(int port) {
		this.clientGroup = new BridgeClientGroup();
		this.responseRouter = new RequestResponseRouter(clientGroup);
		this.messageRouter = new MessageRouter(this, responseRouter::onResponseReceived);
		this.server = new BridgeServer(port, clientGroup, messageRouter, () -> {
			Supplier<String> provider = readyMessageProvider;
			return provider == null ? null : provider.get();
		});
	}

	public void register(MessageType type, IMessageHandler handler) {
		messageRouter.register(type, handler);
	}

	public void setReadyMessageProvider(Supplier<String> provider) {
		this.readyMessageProvider = provider;
	}

	public void start() {
		server.start();
	}

	public void stop() {
		responseRouter.shutdown();
		server.stop();
	}

	public boolean hasClients() {
		return !clientGroup.isEmpty();
	}

	public void broadcast(String json) {
		clientGroup.broadcast(json);
	}

	@Override
	public void sendAck(long id, boolean ok, String error, String info) {
		broadcast(Messages.buildAck(id, ok, error, info).toString());
	}

	public void sendAndAwait(String payload, long timeoutMs,
			Consumer<BridgeResponse> onResponse, Runnable onTimeout) {
		responseRouter.sendAndAwait(payload, timeoutMs, onResponse, onTimeout);
	}

	public void onResponseReceived(String body) {
		responseRouter.onResponseReceived(body);
	}
}
