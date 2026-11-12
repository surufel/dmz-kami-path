package com.kamipath.quest;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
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
	/** The twelve quests that lead to the title. */
	private static final int PATH_QUESTS = 12;
	/** Strongest enemy a level-3000 player (about 3000 per attribute) is expected to beat. */
	private static final double MAX_ENEMY_HEALTH = 250_000;
	private static final double MAX_ENEMY_DAMAGE = 3_500;

	@TempDir
	Path world;

	private Path dmz() {
		return world.resolve("dragonminez");
	}

	private Path questDir() {
		return dmz().resolve("quests").resolve("saga_kami_path");
	}

	private List<JsonObject> sagaQuests() throws IOException {
		List<JsonObject> quests = new ArrayList<>();
		try (Stream<Path> s = Files.list(questDir())) {
			for (Path file : s.filter(p -> p.toString().endsWith(".json")).sorted().toList()) {
				quests.add(JsonParser.parseString(Files.readString(file)).getAsJsonObject());
			}
		}
		return quests;
	}

	private static List<JsonObject> conditions(JsonObject quest) {
		List<JsonObject> out = new ArrayList<>();
		for (JsonElement e : quest.getAsJsonObject("prerequisites").getAsJsonArray("conditions")) out.add(e.getAsJsonObject());
		return out;
	}

	@Test
	void seedsTheSagaManifestAndItsQuests() throws IOException {
		assertTrue(KamiQuestSeeder.seed(world) >= PATH_QUESTS + 1);
		JsonObject saga = JsonParser.parseString(Files.readString(dmz().resolve("sagas").resolve("kami_path.json"))).getAsJsonObject();
		assertEquals("kami_path", saga.get("id").getAsString());
		assertEquals("saga_kami_path", saga.get("questFolder").getAsString());
		assertTrue(sagaQuests().size() >= PATH_QUESTS);
	}

	@Test
	void questsAreNumberedInOrderAndChained() throws IOException {
		KamiQuestSeeder.seed(world);
		List<JsonObject> quests = sagaQuests();
		for (int i = 0; i < quests.size(); i++) {
			JsonObject quest = quests.get(i);
			assertEquals(i + 1, quest.get("id").getAsInt());
			assertEquals("SAGA", quest.get("type").getAsString());
			if (i == 0) continue;
			int expectedPrevious = i;
			assertTrue(conditions(quest).stream().anyMatch(c -> c.get("type").getAsString().equals("SAGA_QUEST")
					&& c.get("sagaId").getAsString().equals("kami_path") && c.get("questId").getAsInt() == expectedPrevious),
					"quest " + (i + 1) + " must follow quest " + i);
		}
	}

	@Test
	void neverOverwrites() throws IOException {
		Path edited = questDir().resolve("01_ascent.json");
		Files.createDirectories(edited.getParent());
		Files.writeString(edited, "{\"id\": 1, \"edited\": true}");
		byte[] before = Files.readAllBytes(edited);
		int first = KamiQuestSeeder.seed(world);
		assertTrue(first > 0);
		assertArrayEquals(before, Files.readAllBytes(edited));
		assertEquals(0, KamiQuestSeeder.seed(world));
	}

	@Test
	void everyQuestGatedNamekianGood() throws IOException {
		KamiQuestSeeder.seed(world);
		for (JsonObject quest : sagaQuests()) {
			List<JsonObject> conditions = conditions(quest);
			assertTrue(conditions.stream().anyMatch(c -> c.get("type").getAsString().equals("RACE")
					&& c.get("race").getAsString().equals("namekian")), quest.get("title") + " must require namekian");
			assertTrue(conditions.stream().anyMatch(c -> c.get("type").getAsString().equals("ALIGNMENT")
					&& c.get("min").getAsInt() == 61), quest.get("title") + " must require GOOD alignment");
		}
	}

	@Test
	void levelGatesMatchSpec() throws IOException {
		KamiQuestSeeder.seed(world);
		List<Integer> gates = new ArrayList<>();
		for (JsonObject quest : sagaQuests().subList(0, PATH_QUESTS)) {
			for (JsonObject cond : conditions(quest)) {
				if (cond.get("type").getAsString().equals("LEVEL")) gates.add(cond.get("minLevel").getAsInt());
			}
		}
		assertEquals(List.of(500, 500, 1200, 1200, 1200, 2200, 2200, 3500, 3500, 3500, 5000, 5000), gates);
	}

	@Test
	void ranksAreGrantedInOrder() throws IOException {
		KamiQuestSeeder.seed(world);
		Map<Integer, Integer> rankByQuest = new TreeMap<>();
		for (JsonObject quest : sagaQuests()) {
			for (JsonElement e : quest.getAsJsonArray("rewards")) {
				JsonObject reward = e.getAsJsonObject();
				if (reward.get("type").getAsString().equals("KAMI_STAGE")) {
					rankByQuest.put(quest.get("id").getAsInt(), reward.get("rank").getAsInt());
				}
			}
		}
		assertEquals(Map.of(2, 1, 5, 2, 7, 3, 10, 4, 12, 5), rankByQuest);
	}

	@Test
	void enemiesAreBeatableAtLevelThreeThousand() throws IOException {
		KamiQuestSeeder.seed(world);
		List<Path> files;
		try (Stream<Path> s = Files.walk(dmz())) {
			files = s.filter(p -> p.toString().endsWith(".json")).toList();
		}
		for (Path file : files) {
			JsonObject quest = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
			if (!quest.has("objectives")) continue;
			for (JsonElement e : quest.getAsJsonArray("objectives")) {
				JsonObject objective = e.getAsJsonObject();
				if (!objective.has("health")) continue;
				assertTrue(objective.get("health").getAsDouble() <= MAX_ENEMY_HEALTH, file + " enemy has too much health");
				assertTrue(objective.get("meleeDamage").getAsDouble() <= MAX_ENEMY_DAMAGE, file + " enemy hits too hard");
				assertTrue(objective.get("kiDamage").getAsDouble() <= MAX_ENEMY_DAMAGE, file + " enemy ki hits too hard");
			}
		}
	}

	@Test
	void oldSideQuestDefaultsAreMovedAside() throws IOException {
		Path old = dmz().resolve("sidequests").resolve("kami_path").resolve("1_pilgrim").resolve("kami_pilgrim_ascent.json");
		Files.createDirectories(old.getParent());
		Files.writeString(old, "{\"id\": \"kami_pilgrim_ascent\"}");
		Path unrelated = dmz().resolve("sidequests").resolve("kami_path").resolve("my_own_quest.json");
		Files.writeString(unrelated, "{\"id\": \"my_own_quest\"}");

		KamiQuestSeeder.seed(world);

		assertFalse(Files.exists(old));
		assertTrue(Files.exists(world.resolve("kamipath").resolve("oldBackup").resolve("sidequests").resolve("kami_path")
				.resolve("1_pilgrim").resolve("kami_pilgrim_ascent.json")));
		assertTrue(Files.exists(unrelated), "files the addon never shipped are left alone");
	}

	private static String bundled(String relative) throws IOException {
		try (java.io.InputStream in = KamiQuestSeeder.class.getResourceAsStream("/data/kamipath/default_quests/" + relative)) {
			assertTrue(in != null, relative + " is not bundled");
			return new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
		}
	}

	private static boolean needsSagaQuest(String questJson, String sagaId, int questId) {
		for (com.google.gson.JsonElement condition : com.google.gson.JsonParser.parseString(questJson).getAsJsonObject()
				.getAsJsonObject("prerequisites").getAsJsonArray("conditions")) {
			com.google.gson.JsonObject c = condition.getAsJsonObject();
			if ("SAGA_QUEST".equals(c.get("type").getAsString()) && sagaId.equals(c.get("sagaId").getAsString())
					&& c.get("questId").getAsInt() == questId) return true;
		}
		return false;
	}

	@Test
	void twoWishesNeedTheFriezaSagaAndThreeNeedTheBuuSaga() throws IOException {
		String two = bundled("sidequests/kami_saga/kami_two_wishes.json");
		String three = bundled("sidequests/kami_saga/kami_three_wishes.json");
		assertTrue(needsSagaQuest(two, "frieza_saga", 22));
		assertTrue(two.contains("\"key\": \"two_wishes\""));
		assertTrue(needsSagaQuest(three, "buu_saga", 42));
		assertTrue(three.contains("\"key\": \"three_wishes\""));
	}

	@Test
	void theOldSingleThirdWishQuestIsRetired() throws IOException {
		Path old = dmz().resolve("sidequests").resolve("kami_saga").resolve("kami_third_wish.json");
		Files.createDirectories(old.getParent());
		Files.writeString(old, "{}");
		KamiQuestSeeder.seed(world);
		assertFalse(Files.exists(old));
		assertTrue(Files.exists(dmz().resolve("sidequests").resolve("kami_saga").resolve("kami_two_wishes.json")));
		assertTrue(Files.exists(dmz().resolve("sidequests").resolve("kami_saga").resolve("kami_three_wishes.json")));
	}
}
