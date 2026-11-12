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
 * Reads the Kami wish list from {@code config/kamipath/kamipath-wishes.json}: the addon's own wishes and
 * any wish a server owner writes (a name, a description, a level requirement and a command).
 * The file is commented JSON, seeded once and never overwritten.
 */
public final class KamiWishFile {
	public static final String FILE_NAME = "kamipath-wishes.json";
	/** The type given to an entry that has a {@code command} and no {@code type}. */
	public static final String COMMAND_TYPE = "kamipath:command";
	private static final String DEFAULT_RESOURCE = "/data/kamipath/default_wishes/" + FILE_NAME;
	private static final Logger LOG = Logger.getLogger("kamipath");

	private KamiWishFile() {
	}

	/**
	 * @param dir the addon's config folder ({@code config/kamipath})
	 * @return the enabled, well-formed wish entries, each with a {@code type}, a {@code description} and a
	 *         {@code levelRequirement}, and with the addon-only {@code enabled} key removed
	 */
	public static List<JsonObject> load(Path dir) {
		Path file = dir.resolve(FILE_NAME);
		List<JsonObject> wishes = new ArrayList<>();
		try {
			if (!Files.exists(file)) seed(file);
			if (!Files.exists(file)) return wishes;
			// The parser skips // comments, so the commented file is plain JSON to it.
			JsonElement root = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8));
			if (!root.isJsonArray()) {
				LOG.warning(FILE_NAME + " must be a list of wishes inside [ ]; no Kami wishes loaded");
				return wishes;
			}
			JsonArray array = root.getAsJsonArray();
			for (int i = 0; i < array.size(); i++) {
				JsonObject wish = normalise(array.get(i), i + 1);
				if (wish != null) wishes.add(wish);
			}
		} catch (JsonParseException | IllegalStateException e) {
			LOG.warning(FILE_NAME + " could not be read (check for a missing comma or quote); no Kami wishes loaded: " + e.getMessage());
			wishes.clear();
		} catch (IOException e) {
			LOG.log(Level.SEVERE, "Could not read " + FILE_NAME, e);
			wishes.clear();
		}
		return wishes;
	}

	/** One entry made ready for loading, or null (with a log line saying why) when it cannot be used. */
	private static JsonObject normalise(JsonElement element, int position) {
		if (!element.isJsonObject()) {
			LOG.warning(FILE_NAME + " wish " + position + " skipped: it is not a { } entry");
			return null;
		}
		JsonObject wish = element.getAsJsonObject().deepCopy();
		JsonElement enabled = wish.remove("enabled");
		if (enabled != null && enabled.isJsonPrimitive() && !enabled.getAsBoolean()) return null;
		if (!isString(wish, "name") || wish.get("name").getAsString().isBlank()) {
			LOG.warning(FILE_NAME + " wish " + position + " skipped: it needs a \"name\"");
			return null;
		}
		String name = wish.get("name").getAsString();
		if (!isString(wish, "type")) {
			if (!wish.has("command")) {
				LOG.warning(FILE_NAME + " wish '" + name + "' skipped: it needs a \"command\" (or a \"type\")");
				return null;
			}
			wish.addProperty("type", COMMAND_TYPE);
		}
		if (COMMAND_TYPE.equals(wish.get("type").getAsString())
				&& (!isString(wish, "command") || !wish.get("command").getAsString().startsWith("/"))) {
			LOG.warning(FILE_NAME + " wish '" + name + "' skipped: its \"command\" must start with \"/\", as in the game");
			return null;
		}
		if (!isString(wish, "description")) wish.addProperty("description", "");
		wish.addProperty("levelRequirement", level(wish.get("levelRequirement")));
		return wish;
	}

	private static int level(JsonElement value) {
		if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) return 0;
		return Math.max(0, value.getAsInt());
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
