package com.kamipath.wish;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class KamiWishFileTest {
	@TempDir
	Path dir;

	private Path file() {
		return dir.resolve("kamipath-wishes.json");
	}

	private List<JsonObject> loadText(String json) throws IOException {
		Files.writeString(file(), json);
		return KamiWishFile.load(dir);
	}

	@Test
	void seedsACommentedDefaultWhenMissing() throws IOException {
		List<JsonObject> wishes = KamiWishFile.load(dir);
		assertTrue(Files.exists(file()));
		assertFalse(wishes.isEmpty());
		assertTrue(wishes.stream().anyMatch(w -> w.get("type").getAsString().equals("kamipath:revive_all")));
		assertTrue(wishes.stream().anyMatch(w -> w.get("type").getAsString().equals("kamipath:race_change")));
		String text = Files.readString(file(), StandardCharsets.UTF_8);
		for (String option : List.of("name", "description", "levelRequirement", "unlock", "enabled", "command")) {
			assertTrue(text.contains("//   " + option + " "), "the header must explain " + option);
		}
	}

	@Test
	void existingFileNotOverwritten() throws IOException {
		Files.writeString(file(), "[{\"name\": \"a\", \"description\": \"b\", \"type\": \"tps\", \"amount\": 5}]");
		byte[] before = Files.readAllBytes(file());
		List<JsonObject> wishes = KamiWishFile.load(dir);
		assertEquals(1, wishes.size());
		assertArrayEquals(before, Files.readAllBytes(file()));
	}

	@Test
	void badEntrySkipped() throws IOException {
		List<JsonObject> wishes = loadText("[42, {\"name\": \"neither type nor command\"}, \"text\","
				+ " {\"description\": \"no name\", \"type\": \"tps\", \"amount\": 5},"
				+ " {\"name\": \"ok\", \"description\": \"d\", \"type\": \"tps\", \"amount\": 5}]");
		assertEquals(1, wishes.size());
		assertEquals("ok", wishes.get(0).get("name").getAsString());
	}

	@Test
	void disabledEntryDropped() throws IOException {
		List<JsonObject> wishes = loadText("[{\"name\": \"off\", \"description\": \"d\", \"type\": \"tps\", \"amount\": 5, \"enabled\": false},"
				+ " {\"name\": \"on\", \"description\": \"d\", \"type\": \"tps\", \"amount\": 5, \"enabled\": true}]");
		assertEquals(1, wishes.size());
		assertEquals("on", wishes.get(0).get("name").getAsString());
	}

	@Test
	void malformedFileGivesNoWishesAndIsKept() throws IOException {
		Files.writeString(file(), "not json [");
		byte[] before = Files.readAllBytes(file());
		assertTrue(KamiWishFile.load(dir).isEmpty());
		assertArrayEquals(before, Files.readAllBytes(file()));
	}

	@Test
	void commentsInTheFileAreAllowed() throws IOException {
		List<JsonObject> wishes = loadText("// header\n[\n  // mine\n  {\"name\": \"a\", \"type\": \"tps\", \"amount\": 5}\n]");
		assertEquals(1, wishes.size());
	}

	@Test
	void aWishToBecomePurelyEvilIsOffered() {
		List<JsonObject> wishes = KamiWishFile.load(dir);
		assertTrue(wishes.stream().anyMatch(w -> w.get("type").getAsString().equals("kamipath:alignment_set")
				&& w.get("value").getAsInt() == 0));
	}

	@Test
	void theTwoRenamedWishesCarryTheirNewNames() {
		List<String> names = KamiWishFile.load(dir).stream().map(w -> w.get("name").getAsString()).toList();
		assertTrue(names.contains("Power Surge"));
		assertTrue(names.contains("Training Growth"));
		assertFalse(names.contains("Great Growth"));
		assertFalse(names.contains("Great Training"));
	}

	@Test
	void everyDefaultWishIsEarnedThroughAQuest() {
		for (JsonObject wish : KamiWishFile.load(dir)) {
			assertTrue(wish.has("unlock"), wish.get("name") + " must name the quest reward that unlocks it");
			assertTrue(List.of("life", "land", "soul", "fortune").contains(wish.get("unlock").getAsString()));
		}
	}

	@Test
	void aCustomWishNeedsOnlyNameDescriptionLevelAndCommand() throws IOException {
		List<JsonObject> wishes = loadText("[{\"name\": \"A Feast\", \"description\": \"Carrots.\", \"levelRequirement\": 1200,"
				+ " \"command\": \"/give @s minecraft:golden_carrot 16\"}]");
		assertEquals(1, wishes.size());
		JsonObject wish = wishes.get(0);
		assertEquals(KamiWishFile.COMMAND_TYPE, wish.get("type").getAsString());
		assertEquals("/give @s minecraft:golden_carrot 16", wish.get("command").getAsString());
		assertEquals(1200, wish.get("levelRequirement").getAsInt());
	}

	@Test
	void aCommandThatDoesNotStartWithASlashIsRejected() throws IOException {
		List<JsonObject> wishes = loadText("[{\"name\": \"bad\", \"description\": \"d\", \"command\": \"give @s minecraft:stone\"},"
				+ " {\"name\": \"empty\", \"description\": \"d\", \"command\": \"\"},"
				+ " {\"name\": \"good\", \"description\": \"d\", \"command\": \"/say hi\"}]");
		assertEquals(1, wishes.size());
		assertEquals("good", wishes.get(0).get("name").getAsString());
	}

	@Test
	void aMissingDescriptionOrLevelGetsItsDefault() throws IOException {
		JsonObject wish = loadText("[{\"name\": \"bare\", \"command\": \"/say hi\"}]").get(0);
		assertEquals("", wish.get("description").getAsString());
		assertEquals(0, wish.get("levelRequirement").getAsInt());
	}

	@Test
	void aNegativeOrUnreadableLevelMeansAnyLevel() throws IOException {
		List<JsonObject> wishes = loadText("[{\"name\": \"a\", \"command\": \"/say a\", \"levelRequirement\": -5},"
				+ " {\"name\": \"b\", \"command\": \"/say b\", \"levelRequirement\": \"lots\"}]");
		assertEquals(0, wishes.get(0).get("levelRequirement").getAsInt());
		assertEquals(0, wishes.get(1).get("levelRequirement").getAsInt());
	}

	@Test
	void theLevelRuleLetsAnyoneThroughAtZero() {
		assertTrue(KamiWishGate.meetsLevel(0, 1));
		assertTrue(KamiWishGate.meetsLevel(3000, 3000));
		assertFalse(KamiWishGate.meetsLevel(3000, 2999));
	}
}
