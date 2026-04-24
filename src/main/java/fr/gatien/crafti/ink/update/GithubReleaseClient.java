package fr.gatien.crafti.ink.update;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fr.gatien.crafti.ink.core.ModLogger;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public final class GithubReleaseClient {

	private final String repositoryFullName;
	private final String userAgent;

	public GithubReleaseClient(String repositoryFullName, String userAgent) {
		this.repositoryFullName = repositoryFullName;
		this.userAgent = userAgent;
	}

	public ReleaseInfo fetchLatest() throws Exception {
		String api = "https://api.github.com/repos/" + repositoryFullName + "/releases/latest";
		HttpURLConnection conn = (HttpURLConnection) new URL(api).openConnection();
		conn.setRequestProperty("User-Agent", userAgent);
		conn.setRequestProperty("Accept", "application/vnd.github.v3+json");
		conn.setConnectTimeout(5000);
		conn.setReadTimeout(5000);

		if (conn.getResponseCode() != 200) {
			ModLogger.get().warn("Update check returned HTTP {}", conn.getResponseCode());
			return null;
		}

		String body = readFully(conn.getInputStream());
		conn.disconnect();

		JsonObject json = new JsonParser().parse(body).getAsJsonObject();
		String tagName = json.get("tag_name").getAsString();
		String remoteVersion = tagName.startsWith("v") ? tagName.substring(1) : tagName;

		String downloadUrl = findJarAsset(json);
		return new ReleaseInfo(remoteVersion, downloadUrl, tagName);
	}

	private static String findJarAsset(JsonObject release) {
		if (!release.has("assets")) return null;
		for (JsonElement el : release.getAsJsonArray("assets")) {
			JsonObject asset = el.getAsJsonObject();
			String name = asset.get("name").getAsString();
			if (name.endsWith(".jar")) {
				return asset.get("browser_download_url").getAsString();
			}
		}
		return null;
	}

	private static String readFully(InputStream in) throws IOException {
		BufferedReader reader = new BufferedReader(new InputStreamReader(in, "UTF-8"));
		StringBuilder sb = new StringBuilder();
		String line;
		while ((line = reader.readLine()) != null) {
			sb.append(line);
		}
		reader.close();
		return sb.toString();
	}
}
