package com.kamipath.dmz;

import com.dragonminez.common.stats.StatsData;
import net.minecraft.server.level.ServerPlayer;

/** Single place where the addon changes DragonMineZ player stats. */
public final class DmzActions {
	private DmzActions() {
	}

	/** Spends a fraction (0..1) of the player's max ki. Returns false, spending nothing, if they lack it. */
	public static boolean spendKi(ServerPlayer player, double fractionOfMax) {
		StatsData data = DmzStats.get(player).orElse(null);
		if (data == null) return false;
		float cost = (float) (data.getMaxEnergy() * Math.max(0.0, Math.min(1.0, fractionOfMax)));
		if (data.getResources().getCurrentEnergy() < cost) return false;
		data.getResources().removeEnergy(cost);
		DmzStats.sync(player);
		return true;
	}

	/** Empties the player's ki. */
	public static void drainKi(ServerPlayer player) {
		DmzStats.get(player).ifPresent(data -> data.getResources().setCurrentEnergy(0));
		DmzStats.sync(player);
	}

	/** Full health, ki and stamina. */
	public static void fullRestore(ServerPlayer player) {
		player.setHealth(player.getMaxHealth());
		DmzStats.get(player).ifPresent(data -> {
			data.getResources().setCurrentEnergy(data.getMaxEnergy());
			data.getResources().setCurrentStamina(data.getMaxStamina());
		});
		DmzStats.sync(player);
	}
}
