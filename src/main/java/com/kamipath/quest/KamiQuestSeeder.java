package com.kamipath.quest;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Copies the bundled Kami Path quests into {@code <world>/dragonminez/sidequests/} so DMZ loads them like
 * its own. Existing files are never overwritten: server owners may edit or delete the path freely.
 */
public final class KamiQuestSeeder {
	private static final String RESOURCE_ROOT = "/data/kamipath/default_quests/";
	private static final Logger LOG = Logger.getLogger("kamipath");

	private KamiQuestSeeder() {
	}

	/** @return how many quest files were written. */
	public static int seed(Path worldRoot) {
		Path target = worldRoot.resolve("dragonminez").resolve("sidequests");
		int written = 0;
		try (InputStream index = KamiQuestSeeder.class.getResourceAsStream(RESOURCE_ROOT + "index.txt")) {
			if (index == null) {
				LOG.severe("Kami Path quest index is missing from the jar; no quests were seeded");
				return 0;
			}
			BufferedReader reader = new BufferedReader(new InputStreamReader(index, StandardCharsets.UTF_8));
			String line;
			while ((line = reader.readLine()) != null) {
				String relative = line.trim();
				if (relative.isEmpty() || relative.contains("..")) continue;
				Path file = target.resolve(relative);
				if (Files.exists(file)) continue;
				try (InputStream quest = KamiQuestSeeder.class.getResourceAsStream(RESOURCE_ROOT + relative)) {
					if (quest == null) {
						LOG.warning("Kami Path quest listed but not bundled: " + relative);
						continue;
					}
					Files.createDirectories(file.getParent());
					Files.copy(quest, file);
					written++;
				}
			}
		} catch (IOException e) {
			LOG.log(Level.SEVERE, "Could not seed Kami Path quests", e);
		}
		return written;
	}
}
