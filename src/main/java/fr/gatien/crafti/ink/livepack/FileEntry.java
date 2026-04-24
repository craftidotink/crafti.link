package fr.gatien.crafti.ink.livepack;

public final class FileEntry {

	public final String path;
	public final String contentBase64;

	public FileEntry(String path, String contentBase64) {
		this.path = path;
		this.contentBase64 = contentBase64;
	}
}
