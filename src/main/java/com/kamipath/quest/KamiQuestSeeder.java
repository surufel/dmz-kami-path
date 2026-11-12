package com.kamipath.quest;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Copies the bundled Kami Path saga (its manifest, its quests and its side quests) into
 * {@code <world>/dragonminez/} so DMZ loads it like one of its own sagas and shows it in the Quest Tree.
 * Existing files are never overwritten: server owners may edit or delete the path freely.
 */
public final class KamiQuestSeeder {
	public static final String SAGA_ID = "kami_path";
	private static final String RESOURCE_ROOT = "/data/kamipath/default_quests/";
	private static final Logger LOG = Logger.getLogger("kamipath");

	/**
	 * Defaults shipped by earlier versions and since replaced. They are moved aside, not deleted, so
	 * the old and new quests do not both show up.
	 */
	static final List<String> RETIRED = List.of(
			"sidequests/kami_path/1_pilgrim/kami_pilgrim_ascent.json",
			"sidequests/kami_path/1_pilgrim/kami_pilgrim_sacred_water.json",
			"sidequests/kami_path/2_apprentice/kami_popo_welcome.json",
			"sidequests/kami_path/2_apprentice/kami_popo_blind_ki.json",
			"sidequests/kami_path/2_apprentice/kami_popo_spar.json",
			"sidequests/kami_path/3_disciple/kami_disciple_dark_half.json",
			"sidequests/kami_path/3_disciple/kami_disciple_vigil.json",
			"sidequests/kami_path/4_candidate/kami_candidate_ultimate.json",
			"sidequests/kami_path/4_candidate/kami_candidate_dragon.json",
			"sidequests/kami_path/4_candidate/kami_candidate_guard.json",
			"sidequests/kami_path/5_ascension/kami_ascension_counsel.json",
			"sidequests/kami_path/5_ascension/kami_ascension_ceremony.json",
			// 1.16.0: the single "third wish" quest became two, tied to the Frieza and Buu sagas.
			"sidequests/kami_saga/kami_third_wish.json");

	private KamiQuestSeeder() {
	}

	/** @return how many quest files were written. */
	public static int seed(Path worldRoot) {
		Path target = worldRoot.resolve("dragonminez");
		retireOldDefaults(worldRoot, target);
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

	/** Moves the 1.0.0 side-quest files to {@code <world>/kamipath/oldBackup/}. */
	private static void retireOldDefaults(Path worldRoot, Path dmzBase) {
		Path backup = worldRoot.resolve("kamipath").resolve("oldBackup");
		for (String relative : RETIRED) {
			Path file = dmzBase.resolve(relative);
			if (!Files.isRegularFile(file)) continue;
			try {
				Path moved = backup.resolve(relative);
				Files.createDirectories(moved.getParent());
				Files.move(file, moved, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
				LOG.info("Kami Path: retired old side quest " + relative + " (moved to kamipath/oldBackup/)");
			} catch (IOException e) {
				LOG.log(Level.WARNING, "Could not retire old Kami Path side quest " + relative + "; delete it by hand", e);
			}
		}
	}
}
