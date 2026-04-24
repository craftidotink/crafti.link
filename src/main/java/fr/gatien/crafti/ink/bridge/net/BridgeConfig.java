package fr.gatien.crafti.ink.bridge.net;

public final class BridgeConfig {

	// 64MB - editor can push a whole cit dump as one frame, 16MB wasnt enough
	public static final int MAX_FRAME_BYTES = 64 * 1024 * 1024;
	public static final int HANDSHAKE_AGGREGATOR_BYTES = 65536;
	// ping every 30s, kill the channel after 180s of no reads. see BridgeServer for the order
	public static final int READER_IDLE_SECONDS = 180;
	public static final int WRITER_IDLE_SECONDS = 30;

	public static final String BIND_HOST = "127.0.0.1";
	public static final String WEBSOCKET_PATH = "/";

	private BridgeConfig() {}
}
