package fr.gatien.crafti.ink.bridge.net;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import fr.gatien.crafti.ink.core.ModLogger;

// one in-flight request at a time - next sendAndAwait overwrites the callback.
// fine for now, editor never runs two concurrent item_share requests.
public final class RequestResponseRouter {

	private final BridgeClientGroup clients;
	private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
		Thread t = new Thread(r, "crafti.ink.ws.timeout");
		t.setDaemon(true);
		return t;
	});

	private volatile Consumer<BridgeResponse> responseCallback;

	public RequestResponseRouter(BridgeClientGroup clients) {
		this.clients = clients;
	}

	public void shutdown() {
		scheduler.shutdownNow();
	}

	public void sendAndAwait(
			String payload,
			long timeoutMs,
			Consumer<BridgeResponse> onResponse,
			Runnable onTimeout) {
		if (clients.isEmpty()) {
			onTimeout.run();
			return;
		}

		AtomicBoolean handled = new AtomicBoolean(false);

		responseCallback = response -> {
			if (handled.compareAndSet(false, true)) {
				responseCallback = null;
				onResponse.accept(response);
			}
		};

		clients.broadcast(payload);

		scheduler.schedule(() -> {
			if (handled.compareAndSet(false, true)) {
				responseCallback = null;
				onTimeout.run();
			}
		}, timeoutMs, TimeUnit.MILLISECONDS);
	}

	public void onResponseReceived(String body) {
		Consumer<BridgeResponse> callback = responseCallback;
		if (callback == null) return;

		BridgeResponse response = parseResponse(body);
		if (response != null) {
			callback.accept(response);
		}
	}

	private static BridgeResponse parseResponse(String body) {
		if (body == null || body.isEmpty()) return null;
		try {
			JsonObject json = new JsonParser().parse(body).getAsJsonObject();
			if (!json.has("ok")) return null;
			boolean ok = json.get("ok").getAsBoolean();
			if (ok) {
				return new BridgeResponse(true, null);
			}
			String message = null;
			if (json.has("error") && json.get("error").isJsonPrimitive()) {
				message = json.get("error").getAsString();
			}
			if (message == null && json.has("info") && json.get("info").isJsonPrimitive()) {
				message = json.get("info").getAsString();
			}
			return new BridgeResponse(false, message != null ? message : "Unknown error");
		} catch (Exception e) {
			ModLogger.get().warn("Failed to parse WebSocket response: {}", e.getMessage());
			return null;
		}
	}
}
