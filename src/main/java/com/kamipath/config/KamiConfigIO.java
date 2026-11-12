package com.kamipath.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

/**
 * Loads {@code kamipath-server.json}. An existing, current-version file is never rewritten. An older or
 * unreadable file is copied to {@code oldBackup/} first, then regenerated (keeping the values it could read).
 */
public final class KamiConfigIO {
	public static final String FILE_NAME = "kamipath-server.json";
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
	private static final Logger LOG = Logger.getLogger("kamipath");

	private KamiConfigIO() {
	}

	public static KamiServerConfig load(Path dir) {
		Path file = dir.resolve(FILE_NAME);
		try {
			Files.createDirectories(dir);
			if (!Files.exists(file)) {
				KamiServerConfig defaults = KamiServerConfig.defaults();
				write(file, defaults);
				return defaults;
			}
			KamiServerConfig loaded = read(file);
			if (loaded == null) {
				backup(dir, file);
				KamiServerConfig defaults = KamiServerConfig.defaults();
				write(file, defaults);
				LOG.warning("kamipath-server.json was unreadable; it was moved to oldBackup/ and defaults were written");
				return defaults;
			}
			if (isOlder(loaded.getConfigVersion(), KamiServerConfig.CURRENT_VERSION)) {
				backup(dir, file);
				KamiServerConfig upgraded = loaded.upgradedFrom(loaded.getConfigVersion());
				write(file, upgraded);
				return upgraded;
			}
			return loaded;
		} catch (IOException e) {
			LOG.log(Level.SEVERE, "Could not load kamipath-server.json; using defaults", e);
			return KamiServerConfig.defaults();
		}
	}

	private static KamiServerConfig read(Path file) throws IOException {
		try {
			return GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), KamiServerConfig.class);
		} catch (JsonParseException | IllegalStateException | NumberFormatException e) {
			return null;
		}
	}

	private static void write(Path file, KamiServerConfig config) throws IOException {
		Files.writeString(file, GSON.toJson(config) + "\n", StandardCharsets.UTF_8);
	}

	private static void backup(Path dir, Path file) throws IOException {
		Path backupDir = dir.resolve("oldBackup");
		Files.createDirectories(backupDir);
		String base = FILE_NAME.replace(".json", "");
		Path target = backupDir.resolve(base + "-" + System.currentTimeMillis() + ".json");
		int n = 1;
		while (Files.exists(target)) target = backupDir.resolve(base + "-" + System.currentTimeMillis() + "-" + n++ + ".json");
		Files.move(file, target, StandardCopyOption.REPLACE_EXISTING);
	}

	/** Semver-ish compare; a missing or unparseable version counts as older. */
	static boolean isOlder(String version, String current) {
		int[] a = parse(version);
		int[] b = parse(current);
		if (a == null) return true;
		for (int i = 0; i < 3; i++) {
			if (a[i] != b[i]) return a[i] < b[i];
		}
		return false;
	}

	private static int[] parse(String version) {
		if (version == null) return null;
		String[] parts = version.trim().split("\\.");
		if (parts.length != 3) return null;
		try {
			return new int[]{Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), Integer.parseInt(parts[2])};
		} catch (NumberFormatException e) {
			return null;
		}
	}
}
