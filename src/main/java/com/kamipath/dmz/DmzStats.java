package com.kamipath.dmz;

import java.util.Optional;

import com.dragonminez.common.network.S2C.StatsSyncS2C;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.dragonminez.server.storage.StorageManager;
import com.kamipath.rank.AlignmentRules;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** Single place where the addon reads DragonMineZ player stats. */
public final class DmzStats {
	public static final String NAMEKIAN = "namekian";

	private DmzStats() {
	}

	public static Optional<StatsData> get(Player player) {
		return player == null ? Optional.empty() : StatsProvider.get(StatsCapability.INSTANCE, player).resolve();
	}

	/**
	 * False while DMZ is still loading the player's data (e.g. database storage) or before they have
	 * created a character. Until then their stats are placeholders and must not drive Kami decisions.
	 */
	public static boolean isReady(ServerPlayer player) {
		if (StorageManager.isLoadPending(player)) return false;
		return get(player).map(data -> data.getStatus().isHasCreatedCharacter()).orElse(false);
	}

	public static boolean isAlive(Player player) {
		return get(player).map(data -> data.getStatus().isAlive()).orElse(true);
	}

	public static int alignment(Player player) {
		return get(player).map(data -> data.getResources().getAlignment()).orElse(0);
	}

	public static boolean isGood(Player player) {
		return AlignmentRules.isGood(alignment(player));
	}

	public static String race(Player player) {
		return get(player).map(data -> data.getCharacter().getRaceName()).orElse("");
	}

	public static boolean isNamekian(Player player) {
		return NAMEKIAN.equalsIgnoreCase(race(player));
	}

	public static int level(Player player) {
		return get(player).map(StatsData::getLevel).orElse(1);
	}

	public static void sync(ServerPlayer player) {
		StatsSyncS2C.sendRequested(player);
	}
}
