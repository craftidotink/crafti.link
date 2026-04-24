package fr.gatien.crafti.ink.bridge.net;

public final class BridgeResponse {

	private final boolean ok;
	private final String message;

	public BridgeResponse(boolean ok, String message) {
		this.ok = ok;
		this.message = message;
	}

	public boolean isOk() {
		return ok;
	}

	public String getMessage() {
		return message;
	}
}
