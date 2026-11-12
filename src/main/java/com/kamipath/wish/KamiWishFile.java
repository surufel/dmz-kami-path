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
	private static final Logger LOG = Logger.getLogger("kamipath");

	private KamiWishFile() {
	}

	/** @return the enabled, well-formed wish entries, with the addon-only {@code enabled} key removed. */
	public static List<JsonObject> load(Path worldRoot) {
		Path file = worldRoot.resolve("kamipath").resolve("wishes").resolve("shenron.json");
		List<JsonObject> wishes = new ArrayList<>();
		try {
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
