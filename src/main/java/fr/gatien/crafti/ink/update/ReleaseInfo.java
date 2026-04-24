package fr.gatien.crafti.ink.update;

public final class ReleaseInfo {

	public final String version;
	public final String jarDownloadUrl;
	public final String tagName;

	public ReleaseInfo(String version, String jarDownloadUrl, String tagName) {
		this.version = version;
		this.jarDownloadUrl = jarDownloadUrl;
		this.tagName = tagName;
	}
}
