package com.kamipath.quest;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class KamiQuestSeederTest {
	@TempDir
	Path world;

	private Path questDir() {
		return world.resolve("dragonminez").resolve("sidequests").resolve("kami_path");
	}

	private List<Path> seeded() throws IOException {
		try (Stream<Path> s = Files.walk(questDir())) {
			return s.filter(p -> p.toString().endsWith(".json")).sorted().toList();
		}
	}

	@Test
	void seedsAllWhenEmpty() throws IOException {
		assertEquals(12, KamiQuestSeeder.seed(world));
		assertEquals(12, seeded().size());
	}

	@Test
	void neverOverwrites() throws IOException {
		Path edited = questDir().resolve("1_pilgrim").resolve("kami_pilgrim_ascent.json");
		Files.createDirectories(edited.getParent());
		Files.writeString(edited, "{\"id\": \"kami_pilgrim_ascent\", \"edited\": true}");
		byte[] before = Files.readAllBytes(edited);
		assertEquals(11, KamiQuestSeeder.seed(world));
		assertArrayEquals(before, Files.readAllBytes(edited));
		assertEquals(0, KamiQuestSeeder.seed(world));
	}

	@Test
	void everyQuestGatedNamekianGood() throws IOException {
		KamiQuestSeeder.seed(world);
		for (Path file : seeded()) {
			JsonObject quest = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
			boolean race = false;
			boolean alignment = false;
			for (JsonElement e : quest.getAsJsonObject("prerequisites").getAsJsonArray("conditions")) {
				JsonObject cond = e.getAsJsonObject();
				String type = cond.get("type").getAsString();
				if (type.equals("RACE") && cond.get("race").getAsString().equals("namekian")) race = true;
				if (type.equals("ALIGNMENT") && cond.get("min").getAsInt() == 61) alignment = true;
			}
			assertTrue(race, file + " must require namekian");
			assertTrue(alignment, file + " must require GOOD alignment");
		}
	}

	@Test
	void levelGatesMatchSpec() throws IOException {
		KamiQuestSeeder.seed(world);
		Map<String, Integer> minLevelByStage = new TreeMap<>();
		for (Path file : seeded()) {
			String stageDir = file.getParent().getFileName().toString();
			JsonObject quest = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
			for (JsonElement e : quest.getAsJsonObject("prerequisites").getAsJsonArray("conditions")) {
				JsonObject cond = e.getAsJsonObject();
				if (cond.get("type").getAsString().equals("LEVEL")) {
					minLevelByStage.merge(stageDir, cond.get("minLevel").getAsInt(), Math::min);
				}
			}
		}
		assertEquals(Map.of("1_pilgrim", 500, "2_apprentice", 1200, "3_disciple", 2200,
				"4_candidate", 3500, "5_ascension", 5000), minLevelByStage);
	}

	@Test
	void finalQuestOfEachStageGrantsItsRank() throws IOException {
		KamiQuestSeeder.seed(world);
		Map<String, Integer> stageRanks = new TreeMap<>();
		for (Path file : seeded()) {
			JsonObject quest = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
			for (JsonElement e : quest.getAsJsonArray("rewards")) {
				JsonObject reward = e.getAsJsonObject();
				if (reward.get("type").getAsString().equals("KAMI_STAGE")) {
					stageRanks.put(file.getParent().getFileName().toString(), reward.get("rank").getAsInt());
				}
			}
		}
		assertEquals(Map.of("1_pilgrim", 1, "2_apprentice", 2, "3_disciple", 3, "4_candidate", 4, "5_ascension", 5), stageRanks);
	}
}
