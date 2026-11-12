package com.kamipath.config;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class KamiConfigIOTest {
	@TempDir
	Path dir;

	private Path file() {
		return dir.resolve("kamipath-server.json");
	}

	private long filesInDir() throws IOException {
		try (Stream<Path> s = Files.list(dir)) {
			return s.count();
		}
	}

	@Test
	void missingFileWritesDefaults() {
		KamiServerConfig config = KamiConfigIO.load(dir);
		assertTrue(Files.exists(file()));
		assertEquals(SeatMode.UNIQUE, config.getSeatMode());
		assertEquals(3, config.getAlignmentGraceDays());
		assertEquals(3600L, config.getReunite().getCooldownSeconds());
		assertEquals(3L, config.getCreateWeights().getCooldownSeconds());
		assertEquals(30L, config.getCreateClothing().getCooldownSeconds());
		assertTrue(config.getClothingDenyList().isEmpty());
		assertEquals(0.25, config.getWeightRankShares().get(3), 1e-9);
	}

	@Test
	void theWrittenFileExplainsEveryOptionAndGivesItsDefault() throws IOException {
		KamiConfigIO.load(dir);
		String text = Files.readString(file(), StandardCharsets.UTF_8);
		JsonObject defaults = new Gson().toJsonTree(KamiServerConfig.defaults()).getAsJsonObject();
		for (String key : defaults.keySet()) {
			int option = text.indexOf("\"" + key + "\":");
			int comment = text.indexOf("// " + key + ": ");
			assertTrue(comment >= 0 && comment < option, "no comment above " + key);
			assertTrue(text.substring(comment, option).contains("(default: "), "no default given for " + key);
		}
		assertTrue(text.contains("// seatMode: How many Kamis"));
		assertTrue(text.contains("(default: \"UNIQUE\")"));
		assertTrue(text.contains("//   cooldownSeconds: Seconds before the power can be used again. 0 = no wait. (default: 3600)"));
		assertTrue(text.contains("//   radarRange: Blocks from the centre of the Kami's radar to its edge. (default: 150)"));
	}

	@Test
	void theCommentedFileReadsBackAsTheSameSettings() throws IOException {
		KamiServerConfig written = KamiConfigIO.load(dir);
		KamiServerConfig read = KamiConfigIO.load(dir);
		Gson gson = new Gson();
		assertEquals(gson.toJsonTree(written.populated()), gson.toJsonTree(read.populated()));
		assertEquals(gson.toJsonTree(KamiServerConfig.defaults()), gson.toJsonTree(read.populated()));
	}

	@Test
	void thereIsNoConfigVersion() throws IOException {
		KamiConfigIO.load(dir);
		assertFalse(Files.readString(file(), StandardCharsets.UTF_8).contains("configVersion"));
	}

	@Test
	void existingFileNotOverwritten() throws IOException {
		String custom = "{\n  // my own note\n  \"alignmentGraceDays\": 7,\n  \"myNote\": \"keep me\"\n}";
		Files.writeString(file(), custom);
		byte[] before = Files.readAllBytes(file());
		KamiServerConfig config = KamiConfigIO.load(dir);
		assertEquals(7, config.getAlignmentGraceDays());
		assertEquals(SeatMode.UNIQUE, config.getSeatMode());
		assertArrayEquals(before, Files.readAllBytes(file()));
		assertEquals(1, filesInDir());
	}

	@Test
	void aFileFromAnOlderVersionIsReadAsItIsWithNoBackup() throws IOException {
		Files.writeString(file(), "{\"configVersion\": \"1.0.0\", \"alignmentGraceDays\": 5, \"seatMode\": \"UNLIMITED\","
				+ " \"reunite\": {\"cooldownSeconds\": 604800}, \"freshStartRadius\": 9}");
		byte[] before = Files.readAllBytes(file());
		KamiServerConfig config = KamiConfigIO.load(dir);
		assertEquals(5, config.getAlignmentGraceDays());
		assertEquals(SeatMode.UNLIMITED, config.getSeatMode());
		assertEquals(604800L, config.getReunite().getCooldownSeconds());
		assertArrayEquals(before, Files.readAllBytes(file()));
		assertEquals(1, filesInDir());
	}

	@Test
	void malformedFileIsLeftAloneAndDefaultsAreUsed() throws IOException {
		Files.writeString(file(), "this is {{ not json");
		byte[] before = Files.readAllBytes(file());
		KamiServerConfig config = KamiConfigIO.load(dir);
		assertEquals(3, config.getAlignmentGraceDays());
		assertArrayEquals(before, Files.readAllBytes(file()));
		assertEquals(1, filesInDir());
	}

	@Test
	void gettersClampBadValues() throws IOException {
		Files.writeString(file(), "{\"restoreEarthRadius\": 99999, \"alignmentGraceDays\": -4, \"healOthers\": {\"cooldownSeconds\": -10}}");
		KamiServerConfig config = KamiConfigIO.load(dir);
		assertEquals(256, config.getRestoreEarthRadius());
		assertEquals(0, config.getAlignmentGraceDays());
		assertEquals(0L, config.getHealOthers().getCooldownSeconds());
		assertEquals(16.0, config.getHealOthers().getRange(), 1e-9);
	}

	@Test
	void kiLocateDefaultsToAFreeToggleForKamiAndTimedUseBelow() {
		KamiServerConfig.KiLocateConfig locate = KamiConfigIO.load(dir).getKiLocate();
		assertEquals(false, locate.isKamiCooldownEnabled());
		assertEquals(0L, locate.getKamiCooldownSeconds());
		assertEquals(60, locate.timingFor(2).durationSeconds());
		assertEquals(600L, locate.timingFor(2).cooldownSeconds());
		assertEquals(120, locate.timingFor(4).durationSeconds());
	}

	@Test
	void kiLocateKamiCooldownAppliesOnlyWhenEnabled() throws IOException {
		Files.writeString(file(), "{\"kiLocate\": {\"kamiCooldownEnabled\": true,"
				+ " \"kamiCooldownSeconds\": 45, \"ranks\": {\"3\": {\"durationSeconds\": 10, \"cooldownSeconds\": 20}}}}");
		KamiServerConfig.KiLocateConfig locate = KamiConfigIO.load(dir).getKiLocate();
		assertEquals(45L, locate.getKamiCooldownSeconds());
		assertEquals(10, locate.timingFor(4).durationSeconds());
		assertEquals(0, locate.timingFor(2).durationSeconds());
	}

	@Test
	void senzuWishCountDefaultsTo32AndCanBeSwitchedOff() throws IOException {
		assertEquals(32, KamiServerConfig.defaults().getSenzuWishCount());
		Files.writeString(file(), "{\"senzuWishCount\": 0}");
		assertEquals(0, KamiConfigIO.load(dir).getSenzuWishCount());
	}
}
