package com.kamipath.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

/**
 * Loads {@code kamipath-server.json}. A missing file is written once, with a comment above every option
 * (see {@link KamiConfigComments}). An existing file is only ever read: it is never rewritten, versioned
 * or backed up. Options missing from it take their defaults, and a file that cannot be read is left
 * alone while the defaults are used.
 */
public final class KamiConfigIO {
	public static final String FILE_NAME = "kamipath-server.json";
	private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();
	private static final Logger LOG = Logger.getLogger("kamipath");

	private KamiConfigIO() {
	}

	public static KamiServerConfig load(Path dir) {
		Path file = dir.resolve(FILE_NAME);
		try {
			Files.createDirectories(dir);
			if (!Files.exists(file)) {
				KamiServerConfig defaults = KamiServerConfig.defaults();
				Files.writeString(file, KamiConfigComments.render(defaults), StandardCharsets.UTF_8);
				return defaults;
			}
			KamiServerConfig loaded = read(file);
			if (loaded == null) {
				LOG.severe("config/kamipath/" + FILE_NAME + " could not be read (check for a missing comma or quote);"
						+ " the defaults are used until it is fixed. Delete the file to get a fresh one.");
				return KamiServerConfig.defaults();
			}
			return loaded;
		} catch (IOException e) {
			LOG.log(Level.SEVERE, "Could not load " + FILE_NAME + "; using defaults", e);
			return KamiServerConfig.defaults();
		}
	}

	/** Gson's reader skips {@code //} comments, so the commented file is plain JSON to it. */
	private static KamiServerConfig read(Path file) throws IOException {
		try {
			return GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), KamiServerConfig.class);
		} catch (JsonParseException | IllegalStateException | NumberFormatException e) {
			return null;
		}
	}
}
