package com.kamipath.wish;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class KamiWishFileTest {
	@TempDir
	Path world;

	private Path file() {
		return world.resolve("kamipath").resolve("wishes").resolve("shenron.json");
	}

	@Test
	void seedsDefaultWhenMissing() {
		List<JsonObject> wishes = KamiWishFile.load(world);
		assertTrue(Files.exists(file()));
		assertFalse(wishes.isEmpty());
		assertTrue(wishes.stream().anyMatch(w -> w.get("type").getAsString().equals("kamipath:revive_all")));
		assertTrue(wishes.stream().anyMatch(w -> w.get("type").getAsString().equals("kamipath:race_change")));
	}

	@Test
	void existingFileNotOverwritten() throws IOException {
		Files.createDirectories(file().getParent());
		Files.writeString(file(), "[{\"name\": \"a\", \"description\": \"b\", \"type\": \"tps\", \"amount\": 5}]");
		byte[] before = Files.readAllBytes(file());
		List<JsonObject> wishes = KamiWishFile.load(world);
		assertEquals(1, wishes.size());
		assertArrayEquals(before, Files.readAllBytes(file()));
	}

	@Test
	void badEntrySkipped() throws IOException {
		Files.createDirectories(file().getParent());
		Files.writeString(file(), "[42, {\"name\": \"no type\"}, \"text\", {\"name\": \"ok\", \"description\": \"d\", \"type\": \"tps\", \"amount\": 5}]");
		List<JsonObject> wishes = KamiWishFile.load(world);
		assertEquals(1, wishes.size());
		assertEquals("ok", wishes.get(0).get("name").getAsString());
	}

	@Test
	void disabledEntryDropped() throws IOException {
		Files.createDirectories(file().getParent());
		Files.writeString(file(), "[{\"name\": \"off\", \"description\": \"d\", \"type\": \"tps\", \"amount\": 5, \"enabled\": false},"
				+ " {\"name\": \"on\", \"description\": \"d\", \"type\": \"tps\", \"amount\": 5, \"enabled\": true}]");
		List<JsonObject> wishes = KamiWishFile.load(world);
		assertEquals(1, wishes.size());
		assertEquals("on", wishes.get(0).get("name").getAsString());
	}

	@Test
	void malformedFileGivesNoWishesAndIsKept() throws IOException {
		Files.createDirectories(file().getParent());
		Files.writeString(file(), "not json [");
		byte[] before = Files.readAllBytes(file());
		assertTrue(KamiWishFile.load(world).isEmpty());
		assertArrayEquals(before, Files.readAllBytes(file()));
	}

	@Test
	void darknessShippedDisabled() {
		List<JsonObject> wishes = KamiWishFile.load(world);
		assertFalse(wishes.stream().anyMatch(w -> w.get("name").getAsString().equals("wish.kamipath.darkness.name")));
		assertTrue(wishes.stream().anyMatch(w -> w.get("name").getAsString().equals("wish.kamipath.purify.name")));
	}

	@Test
	void everyDefaultWishIsEarnedThroughAQuest() {
		for (JsonObject wish : KamiWishFile.load(world)) {
			assertTrue(wish.has("unlock"), wish.get("name") + " must name the quest reward that unlocks it");
			assertTrue(List.of("life", "land", "soul", "fortune").contains(wish.get("unlock").getAsString()));
		}
	}

	@Test
	void untouchedOldDefaultIsReplacedByTheCurrentOne() throws IOException {
		Files.createDirectories(file().getParent());
		try (java.io.InputStream in = KamiWishFile.class.getResourceAsStream("/data/kamipath/default_wishes/shenron_1.0.0.json")) {
			Files.copy(in, file());
		}
		List<JsonObject> wishes = KamiWishFile.load(world);
		assertTrue(wishes.stream().allMatch(w -> w.has("unlock")));
		assertTrue(Files.exists(world.resolve("kamipath").resolve("oldBackup").resolve("wishes").resolve("shenron-1.0.0.json")));
	}

	@Test
	void editedOldFileIsKept() throws IOException {
		Files.createDirectories(file().getParent());
		Files.writeString(file(), "[{\"name\": \"mine\", \"description\": \"d\", \"type\": \"tps\", \"amount\": 5}]");
		byte[] before = Files.readAllBytes(file());
		KamiWishFile.load(world);
		assertArrayEquals(before, Files.readAllBytes(file()));
	}

	@Test
	void untouched170DefaultIsReplacedAndItsRemovedWishesAreGone() throws IOException {
		Files.createDirectories(file().getParent());
		try (java.io.InputStream in = KamiWishFile.class.getResourceAsStream("/data/kamipath/default_wishes/shenron_1.7.0.json")) {
			Files.copy(in, file());
		}
		List<JsonObject> wishes = KamiWishFile.load(world);
		assertTrue(wishes.stream().noneMatch(w -> w.get("type").getAsString().equals("kamipath:safe_passage")));
		assertTrue(wishes.stream().noneMatch(w -> w.get("type").getAsString().equals("kamipath:fresh_start")));
		assertTrue(wishes.stream().noneMatch(w -> w.get("name").getAsString().contains("senzu")));
		assertTrue(Files.exists(world.resolve("kamipath").resolve("oldBackup").resolve("wishes").resolve("shenron-1.7.0.json")));
	}
}
