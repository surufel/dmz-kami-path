package com.kamipath.wish;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

/**
 * Reads the Kami wish list from {@code <world>/kamipath/wishes/shenron.json}. It lives in the addon's own
 * folder because DMZ treats every file in its {@code wishes/} folder as a separate dragon.
 * The file is seeded once and never overwritten.
 */
public final class KamiWishFile {
	private static final String DEFAULT_RESOURCE = "/data/kamipath/default_wishes/shenron.json";
	/** Versions whose default list is kept in the jar, only to recognise a world file nobody edited. */
	private static final String[] LEGACY_VERSIONS = {"1.0.0", "1.7.0"};
	private static final Logger LOG = Logger.getLogger("kamipath");

	private KamiWishFile() {
	}

	/** @return the enabled, well-formed wish entries, with the addon-only {@code enabled} key removed. */
	public static List<JsonObject> load(Path worldRoot) {
		Path file = worldRoot.resolve("kamipath").resolve("wishes").resolve("shenron.json");
		List<JsonObject> wishes = new ArrayList<>();
		try {
			if (Files.exists(file)) retireUntouchedLegacyDefault(worldRoot, file);
			if (!Files.exists(file)) seed(file);
			if (!Files.exists(file)) return wishes;
			JsonElement root = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8));
			if (!root.isJsonArray()) {
				LOG.warning("kamipath/wishes/shenron.json must be a JSON array; no Kami wishes loaded");
				return wishes;
			}
			JsonArray array = root.getAsJsonArray();
			for (int i = 0; i < array.size(); i++) {
				JsonElement element = array.get(i);
				if (!element.isJsonObject() || !isString(element.getAsJsonObject(), "type")) {
					LOG.warning("kamipath/wishes/shenron.json entry " + i + " skipped: not a wish object with a 'type'");
					continue;
				}
				JsonObject wish = element.getAsJsonObject().deepCopy();
				JsonElement enabled = wish.remove("enabled");
				if (enabled != null && enabled.isJsonPrimitive() && !enabled.getAsBoolean()) continue;
				wishes.add(wish);
			}
		} catch (JsonParseException | IllegalStateException e) {
			LOG.warning("kamipath/wishes/shenron.json is malformed; no Kami wishes loaded: " + e.getMessage());
			wishes.clear();
		} catch (IOException e) {
			LOG.log(Level.SEVERE, "Could not read kamipath/wishes/shenron.json", e);
			wishes.clear();
		}
		return wishes;
	}

	private static boolean isString(JsonObject object, String key) {
		return object.has(key) && object.get(key).isJsonPrimitive() && object.get(key).getAsJsonPrimitive().isString();
	}

	/**
	 * A wish file that is still exactly an older default (nobody edited it) is moved to
	 * {@code kamipath/oldBackup/} so the current default is seeded in its place.
	 * An edited file is always kept as it is.
	 */
	private static void retireUntouchedLegacyDefault(Path worldRoot, Path file) throws IOException {
		JsonElement current;
		try {
			current = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8));
		} catch (JsonParseException | IllegalStateException e) {
			// An unreadable file is not an old default: leave it for the normal error path.
			return;
		}
		for (String version : LEGACY_VERSIONS) {
			try (InputStream in = KamiWishFile.class.getResourceAsStream("/data/kamipath/default_wishes/shenron_" + version + ".json")) {
				if (in == null) continue;
				JsonElement legacy = JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8));
				if (!legacy.equals(current)) continue;
				Path backup = worldRoot.resolve("kamipath").resolve("oldBackup").resolve("wishes").resolve("shenron-" + version + ".json");
				Files.createDirectories(backup.getParent());
				Files.move(file, backup, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
				LOG.info("kamipath/wishes/shenron.json was the unedited " + version
						+ " default; it was moved to kamipath/oldBackup/ and replaced by the current default");
				return;
			}
		}
	}

	private static void seed(Path file) throws IOException {
		try (InputStream in = KamiWishFile.class.getResourceAsStream(DEFAULT_RESOURCE)) {
			if (in == null) {
				LOG.severe("Default Kami wish list is missing from the jar");
				return;
			}
			Files.createDirectories(file.getParent());
			Files.copy(in, file);
		}
	}
}
