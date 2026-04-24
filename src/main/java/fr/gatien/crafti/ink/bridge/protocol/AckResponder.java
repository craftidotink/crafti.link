package fr.gatien.crafti.ink.bridge.protocol;

public final class AckResponder {

	public interface ISink {
		void sendAck(long id, boolean ok, String error, String info);
	}

	private final ISink sink;
	private final Long id;

	public AckResponder(ISink sink, Long id) {
		this.sink = sink;
		this.id = id;
	}

	public boolean hasId() {
		return id != null;
	}

	public Long idOrNull() {
		return id;
	}

	public void ok() {
		ok(null);
	}

	public void ok(String info) {
		if (id == null) return;
		sink.sendAck(id, true, null, info);
	}

	public void error(String message) {
		if (id == null) return;
		sink.sendAck(id, false, message, null);
	}
}
