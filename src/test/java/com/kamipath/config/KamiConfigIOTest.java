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

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class KamiConfigIOTest {
	@TempDir
	Path dir;

	private Path file() {
		return dir.resolve("kamipath-server.json");
	}

	private long backups() throws IOException {
		Path backup = dir.resolve("oldBackup");
		if (!Files.isDirectory(backup)) return 0;
		try (Stream<Path> s = Files.list(backup)) {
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
	void existingFileNotOverwritten() throws IOException {
		String custom = "{\n  \"configVersion\": \"1.2.0\",\n  \"alignmentGraceDays\": 7,\n  \"myNote\": \"keep me\"\n}";
		Files.writeString(file(), custom);
		byte[] before = Files.readAllBytes(file());
		KamiServerConfig config = KamiConfigIO.load(dir);
		assertEquals(7, config.getAlignmentGraceDays());
		assertEquals(SeatMode.UNIQUE, config.getSeatMode());
		assertArrayEquals(before, Files.readAllBytes(file()));
		assertEquals(0, backups());
	}

	@Test
	void olderVersionBackedUpAndRegenerated() throws IOException {
		Files.writeString(file(), "{\"configVersion\": \"0.9.0\", \"alignmentGraceDays\": 5, \"seatMode\": \"UNLIMITED\"}");
		KamiServerConfig config = KamiConfigIO.load(dir);
		assertEquals(1, backups());
		assertEquals(5, config.getAlignmentGraceDays());
		assertEquals(SeatMode.UNLIMITED, config.getSeatMode());
		String rewritten = Files.readString(file(), StandardCharsets.UTF_8);
		assertTrue(rewritten.contains("\"1.2.0\""));
		assertTrue(rewritten.contains("\"alignmentGraceDays\": 5"));
	}

	@Test
	void upgradeTo110ResetsPowerCooldownsButKeepsOtherSettings() throws IOException {
		Files.writeString(file(), "{\"configVersion\": \"1.0.0\", \"alignmentGraceDays\": 5,"
				+ " \"reunite\": {\"cooldownSeconds\": 604800}, \"createWeights\": {\"cooldownSeconds\": 1200},"
				+ " \"healOthers\": {\"cooldownSeconds\": 77}}");
		KamiServerConfig config = KamiConfigIO.load(dir);
		assertEquals(1, backups());
		assertEquals(3600L, config.getReunite().getCooldownSeconds());
		assertEquals(3L, config.getCreateWeights().getCooldownSeconds());
		assertEquals(77L, config.getHealOthers().getCooldownSeconds());
		assertEquals(5, config.getAlignmentGraceDays());
	}

	@Test
	void malformedFileIsBackedUpNotCrashed() throws IOException {
		Files.writeString(file(), "this is {{ not json");
		KamiServerConfig config = KamiConfigIO.load(dir);
		assertEquals(3, config.getAlignmentGraceDays());
		assertEquals(1, backups());
		assertTrue(Files.readString(file()).contains("\"1.2.0\""));
	}

	@Test
	void gettersClampBadValues() throws IOException {
		Files.writeString(file(), "{\"configVersion\": \"1.2.0\", \"restoreEarthRadius\": 99999, \"alignmentGraceDays\": -4, \"healOthers\": {\"cooldownSeconds\": -10}}");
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
		Files.writeString(file(), "{\"configVersion\": \"1.2.0\", \"kiLocate\": {\"kamiCooldownEnabled\": true,"
				+ " \"kamiCooldownSeconds\": 45, \"ranks\": {\"3\": {\"durationSeconds\": 10, \"cooldownSeconds\": 20}}}}");
		KamiServerConfig.KiLocateConfig locate = KamiConfigIO.load(dir).getKiLocate();
		assertEquals(45L, locate.getKamiCooldownSeconds());
		assertEquals(10, locate.timingFor(4).durationSeconds());
		assertEquals(0, locate.timingFor(2).durationSeconds());
	}

	@Test
	void senzuWishCountDefaultsTo32AndCanBeSwitchedOff() throws IOException {
		assertEquals(32, KamiServerConfig.defaults().getSenzuWishCount());
		Files.writeString(file(), "{\"configVersion\": \"1.2.0\", \"senzuWishCount\": 0}");
		assertEquals(0, KamiConfigIO.load(dir).getSenzuWishCount());
	}

	@Test
	void upgradeTo120DropsTheRemovedWishSettingsAndKeepsTheRest() throws IOException {
		Files.writeString(file(), "{\"configVersion\": \"1.1.0\", \"freshStartRadius\": 9, \"harvestRadius\": 40,"
				+ " \"safePassage\": [{\"structure\": \"a:b\", \"advancement\": \"a:b\"}]}");
		KamiServerConfig config = KamiConfigIO.load(dir);
		assertEquals(40, config.getHarvestRadius());
		String rewritten = Files.readString(file(), StandardCharsets.UTF_8);
		assertTrue(rewritten.contains("\"1.2.0\""));
		assertTrue(rewritten.contains("\"senzuWishCount\": 32"));
		assertFalse(rewritten.contains("freshStartRadius"));
		assertFalse(rewritten.contains("safePassage"));
		assertEquals(1, backups());
	}
}
