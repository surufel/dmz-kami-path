package com.kamipath.config;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.kamipath.power.LocateRules;

/**
 * Server config, stored as human-editable JSON in {@code config/kamipath/kamipath-server.json}.
 * Fields are nullable so a partial or hand-edited file still loads; getters supply defaults and clamp.
 */
public final class KamiServerConfig {
	public static final String CURRENT_VERSION = "1.1.0";

	/** One power's tuning. Unused keys for a power are simply ignored. */
	public static final class PowerConfig {
		private Long cooldownSeconds;
		private Double range;
		private Double kiCostPercent;
		private Integer durationSeconds;
		private Double areaRadius;

		public PowerConfig() {
		}

		PowerConfig(long cooldownSeconds, double range, double kiCostPercent, int durationSeconds, double areaRadius) {
			this.cooldownSeconds = cooldownSeconds;
			this.range = range;
			this.kiCostPercent = kiCostPercent;
			this.durationSeconds = durationSeconds;
			this.areaRadius = areaRadius;
		}

		/** For actions that have no cooldown, range or cost. */
		public static PowerConfig none() {
			return new PowerConfig(0, 0, 0, 0, 0);
		}

		static PowerConfig resolve(PowerConfig user, PowerConfig def) {
			if (user == null) return def;
			return new PowerConfig(
					Math.max(0L, user.cooldownSeconds != null ? user.cooldownSeconds : def.cooldownSeconds),
					clamp(user.range != null ? user.range : def.range, 0.0, 256.0),
					clamp(user.kiCostPercent != null ? user.kiCostPercent : def.kiCostPercent, 0.0, 100.0),
					Math.max(0, user.durationSeconds != null ? user.durationSeconds : def.durationSeconds),
					clamp(user.areaRadius != null ? user.areaRadius : def.areaRadius, 0.0, 256.0));
		}

		public long getCooldownSeconds() {
			return cooldownSeconds;
		}

		public double getRange() {
			return range;
		}

		public double getKiCostPercent() {
			return kiCostPercent;
		}

		public int getDurationSeconds() {
			return durationSeconds;
		}

		public double getAreaRadius() {
			return areaRadius;
		}
	}

	/**
	 * Ki Locate tuning. The Kami switches it on and off freely and sees a radar; lower ranks get a timed
	 * pointer to the nearest ball, with a duration and cooldown per rank.
	 */
	public static final class KiLocateConfig {
		/** The timing of one rank, as written in the file. */
		public static final class Timing {
			private Integer durationSeconds;
			private Long cooldownSeconds;

			public Timing() {
			}

			Timing(int durationSeconds, long cooldownSeconds) {
				this.durationSeconds = durationSeconds;
				this.cooldownSeconds = cooldownSeconds;
			}
		}

		private Boolean kamiCooldownEnabled;
		private Long kamiCooldownSeconds;
		private Integer radarRange;
		private Map<Integer, Timing> ranks;

		public KiLocateConfig() {
		}

		static KiLocateConfig resolve(KiLocateConfig user) {
			KiLocateConfig out = new KiLocateConfig();
			KiLocateConfig in = user != null ? user : out;
			out.kamiCooldownEnabled = in.kamiCooldownEnabled != null && in.kamiCooldownEnabled;
			out.kamiCooldownSeconds = in.kamiCooldownSeconds != null ? Math.max(0L, in.kamiCooldownSeconds) : 60L;
			out.radarRange = in.radarRange != null ? Math.max(16, Math.min(in.radarRange, 100000)) : 150;
			Map<Integer, Timing> resolved = new LinkedHashMap<>();
			if (in.ranks == null || in.ranks.isEmpty()) {
				resolved.put(2, new Timing(60, 600));
				resolved.put(3, new Timing(90, 450));
				resolved.put(4, new Timing(120, 300));
			} else {
				in.ranks.forEach((rank, timing) -> {
					if (rank == null || timing == null) return;
					resolved.put(rank, new Timing(
							timing.durationSeconds != null ? Math.max(1, Math.min(timing.durationSeconds, 86400)) : 60,
							timing.cooldownSeconds != null ? Math.max(0L, timing.cooldownSeconds) : 600L));
				});
			}
			out.ranks = resolved;
			return out;
		}

		/** Whether the Kami has to wait between uses. Off by default: the Kami toggles freely. */
		public boolean isKamiCooldownEnabled() {
			return kamiCooldownEnabled;
		}

		/** The cooldown of the Kami in seconds; 0 when the cooldown is disabled. */
		public long getKamiCooldownSeconds() {
			return kamiCooldownEnabled ? kamiCooldownSeconds : 0L;
		}

		/** World distance, in blocks, shown at the edge of the radar. */
		public int getRadarRange() {
			return radarRange;
		}

		/** Duration and cooldown for a rank below Kami. */
		public LocateRules.RankTiming timingFor(int rank) {
			Map<Integer, LocateRules.RankTiming> timings = new LinkedHashMap<>();
			ranks.forEach((r, t) -> timings.put(r, new LocateRules.RankTiming(t.durationSeconds, t.cooldownSeconds)));
			return LocateRules.timingFor(rank, timings);
		}
	}

	/** A Safe Passage destination: a DMZ structure and the advancement that proves the player found it. */
	public static final class Passage {
		private String structure;
		private String advancement;

		public Passage() {
		}

		Passage(String structure, String advancement) {
			this.structure = structure;
			this.advancement = advancement;
		}

		public String getStructure() {
			return structure == null ? "" : structure;
		}

		public String getAdvancement() {
			return advancement == null ? "" : advancement;
		}
	}

	private static final PowerConfig DEF_HEAL_OTHERS = new PowerConfig(120, 16, 25, 0, 8);
	private static final PowerConfig DEF_CREATE_WEIGHTS = new PowerConfig(3, 8, 5, 0, 0);
	private static final PowerConfig DEF_CREATE_CLOTHING = new PowerConfig(30, 8, 0, 0, 0);
	private static final PowerConfig DEF_KAMI_BLESS = new PowerConfig(1800, 16, 0, 0, 0);
	/** Three Minecraft days (3 x 20 minutes). */
	private static final PowerConfig DEF_REUNITE = new PowerConfig(3600, 0, 0, 0, 0);

	private String configVersion;
	private SeatMode seatMode;
	private Integer alignmentGraceDays;
	private Boolean inertBallsWhenKamiDead;
	private Integer successionAcceptSeconds;
	private Boolean showRankInNames;

	private KiLocateConfig kiLocate;
	private PowerConfig healOthers;
	private PowerConfig createWeights;
	private PowerConfig createClothing;
	private PowerConfig kamiBless;
	private PowerConfig reunite;

	private Map<Integer, Double> weightRankShares;
	private List<String> clothingDenyList;
	private List<Passage> safePassage;

	private Integer restoreEarthRadius;
	private Integer harvestRadius;
	private Integer freshStartRadius;
	private Integer divineBoonMinutes;
	private Double divineBoonTpMultiplier;

	/** A fully populated config holding every default. */
	public static KamiServerConfig defaults() {
		return new KamiServerConfig().populated();
	}

	/**
	 * Carries an older file's settings into this version. Sections whose defaults or meaning changed since
	 * {@code fromVersion} are reset to the new defaults; the old file is kept in {@code oldBackup/}.
	 */
	public KamiServerConfig upgradedFrom(String fromVersion) {
		KamiServerConfig out = populated();
		if (KamiConfigIO.isOlder(fromVersion, "1.1.0")) {
			// 1.1.0: much shorter power cooldowns, Ki Locate has per-rank timing, and every DMZ outfit is allowed unless denied.
			out.createWeights = DEF_CREATE_WEIGHTS;
			out.createClothing = DEF_CREATE_CLOTHING;
			out.reunite = DEF_REUNITE;
			out.kiLocate = KiLocateConfig.resolve(null);
			out.clothingDenyList = new ArrayList<>();
		}
		return out;
	}

	/** A copy with every key present (current values where set, defaults elsewhere), for writing to disk. */
	public KamiServerConfig populated() {
		KamiServerConfig out = new KamiServerConfig();
		out.configVersion = CURRENT_VERSION;
		out.seatMode = getSeatMode();
		out.alignmentGraceDays = getAlignmentGraceDays();
		out.inertBallsWhenKamiDead = getInertBallsWhenKamiDead();
		out.successionAcceptSeconds = getSuccessionAcceptSeconds();
		out.showRankInNames = getShowRankInNames();
		out.kiLocate = getKiLocate();
		out.healOthers = getHealOthers();
		out.createWeights = getCreateWeights();
		out.createClothing = getCreateClothing();
		out.kamiBless = getKamiBless();
		out.reunite = getReunite();
		out.weightRankShares = new LinkedHashMap<>(getWeightRankShares());
		out.clothingDenyList = new ArrayList<>(getClothingDenyList());
		out.safePassage = new ArrayList<>(getSafePassage());
		out.restoreEarthRadius = getRestoreEarthRadius();
		out.harvestRadius = getHarvestRadius();
		out.freshStartRadius = getFreshStartRadius();
		out.divineBoonMinutes = getDivineBoonMinutes();
		out.divineBoonTpMultiplier = getDivineBoonTpMultiplier();
		return out;
	}

	public String getConfigVersion() {
		return configVersion;
	}

	public SeatMode getSeatMode() {
		return seatMode != null ? seatMode : SeatMode.UNIQUE;
	}

	public int getAlignmentGraceDays() {
		return alignmentGraceDays != null ? Math.max(0, alignmentGraceDays) : 3;
	}

	public boolean getInertBallsWhenKamiDead() {
		return inertBallsWhenKamiDead == null || inertBallsWhenKamiDead;
	}

	public int getSuccessionAcceptSeconds() {
		return successionAcceptSeconds != null ? Math.max(5, successionAcceptSeconds) : 60;
	}

	public KiLocateConfig getKiLocate() {
		return KiLocateConfig.resolve(kiLocate);
	}

	/** Whether "Name, Rank" is shown in chat, above heads and in the player list. */
	public boolean getShowRankInNames() {
		return showRankInNames == null || showRankInNames;
	}

	public PowerConfig getHealOthers() {
		return PowerConfig.resolve(healOthers, DEF_HEAL_OTHERS);
	}

	public PowerConfig getCreateWeights() {
		return PowerConfig.resolve(createWeights, DEF_CREATE_WEIGHTS);
	}

	public PowerConfig getCreateClothing() {
		return PowerConfig.resolve(createClothing, DEF_CREATE_CLOTHING);
	}

	public PowerConfig getKamiBless() {
		return PowerConfig.resolve(kamiBless, DEF_KAMI_BLESS);
	}

	public PowerConfig getReunite() {
		return PowerConfig.resolve(reunite, DEF_REUNITE);
	}

	/** Rank -> share (0..1) of DMZ's max requestable weight that rank may create. */
	public Map<Integer, Double> getWeightRankShares() {
		Map<Integer, Double> out = new LinkedHashMap<>();
		if (weightRankShares == null || weightRankShares.isEmpty()) {
			out.put(3, 0.25);
			out.put(4, 0.60);
			out.put(5, 1.0);
			return out;
		}
		weightRankShares.forEach((rank, share) -> {
			if (rank != null && share != null) out.put(rank, clamp(share, 0.0, 1.0));
		});
		return out;
	}

	/**
	 * DMZ armor set ids (item id prefix, e.g. {@code piccolo_armor}) the Kami may NOT materialize.
	 * Every other DragonMineZ outfit is allowed.
	 */
	public List<String> getClothingDenyList() {
		if (clothingDenyList == null) return List.of();
		return clothingDenyList.stream().filter(s -> s != null && !s.isBlank()).toList();
	}

	public List<Passage> getSafePassage() {
		if (safePassage == null) {
			return List.of(new Passage("dragonminez:kamilookout", "dragonminez:kamilookout"),
					new Passage("dragonminez:goku_house", "dragonminez:gokuhouse"),
					new Passage("dragonminez:roshi_house", "dragonminez:roshihouse"));
		}
		return safePassage.stream().filter(p -> p != null && !p.getStructure().isBlank()).toList();
	}

	public int getRestoreEarthRadius() {
		return radius(restoreEarthRadius, 64);
	}

	public int getHarvestRadius() {
		return radius(harvestRadius, 32);
	}

	public int getFreshStartRadius() {
		return radius(freshStartRadius, 16);
	}

	public int getDivineBoonMinutes() {
		return divineBoonMinutes != null ? Math.max(1, Math.min(divineBoonMinutes, 1440)) : 30;
	}

	public double getDivineBoonTpMultiplier() {
		return divineBoonTpMultiplier != null ? clamp(divineBoonTpMultiplier, 1.0, 100.0) : 1.5;
	}

	private static int radius(Integer value, int fallback) {
		return value != null ? Math.max(1, Math.min(value, 256)) : fallback;
	}

	private static double clamp(double value, double min, double max) {
		if (Double.isNaN(value)) return min;
		return Math.max(min, Math.min(max, value));
	}
}
