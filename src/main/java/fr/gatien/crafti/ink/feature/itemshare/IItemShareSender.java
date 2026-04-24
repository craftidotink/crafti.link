package fr.gatien.crafti.ink.feature.itemshare;

public interface IItemShareSender {

	boolean isConnected();

	// callbacks fire on some random thread, hop to MC thread yourself if needed
	void sendAndAwait(String jsonPayload, long timeoutMs,
					  IItemShareResponseHandler onResponse, Runnable onTimeout);
}
