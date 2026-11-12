package com.kamipath.wish;

import java.util.List;

import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.wish.Wish;
import com.kamipath.dmz.DmzStats;
import com.kamipath.seat.KamiSeatService;
import com.kamipath.seat.KamiWorldFlags;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Base for every addon wish type. The server-side gate lives here: a Kami wish is only granted while a
 * living, pure Kami holds the seat, that Kami has learned it, and the wisher is of the level it asks for,
 * no matter what the client sent.
 */
public abstract class KamiWish extends Wish {
	/** Optional {@code "unlock"} key from the wish file: the quest reward that makes this wish available. */
	private String unlock;
	/** Optional {@code "levelRequirement"} from the wish file; 0 or absent means any level. */
	private Integer levelRequirement;

	protected KamiWish(String name, String description, String type) {
		super(name, description, type);
	}

	public String getUnlock() {
		return unlock;
	}

	public int getLevelRequirement() {
		return levelRequirement == null ? 0 : Math.max(0, levelRequirement);
	}

	@Override
	public final void grant(ServerPlayer player) {
		if (refuse(player, unlock, getLevelRequirement())) return;
		grantKami(player);
	}

	@Override
	public final void grant(ServerPlayer wisher, List<ServerPlayer> targets) {
		if (refuse(wisher, unlock, getLevelRequirement())) return;
		grantKami(wisher, targets);
	}

	@Override
	public List<Component> getTooltipExtras(StatsData data) {
		return levelTooltip(getLevelRequirement(), data);
	}

	protected abstract void grantKami(ServerPlayer player);

	protected void grantKami(ServerPlayer wisher, List<ServerPlayer> targets) {
		grantKami(wisher);
	}

	/** "Requires level N" under the wish, red while the viewer is below it; nothing for a wish open to all. */
	static List<Component> levelTooltip(int levelRequirement, StatsData data) {
		if (levelRequirement <= 0) return List.of();
		boolean met = data != null && KamiWishGate.meetsLevel(levelRequirement, data.getLevel());
		return List.of(Component.translatable("wish.kamipath.level_tooltip", levelRequirement)
				.withStyle(met ? ChatFormatting.GREEN : ChatFormatting.RED));
	}

	/**
	 * @return true (after telling the player) when no living, pure Kami backs the wish, when that Kami
	 *         has not yet earned it, or when the wisher is below the level the wish asks for.
	 */
	static boolean refuse(ServerPlayer player, String unlockKey, int levelRequirement) {
		if (!KamiSeatService.upgradeActive(player.server)) {
			player.sendSystemMessage(Component.translatable("wish.kamipath.no_kami").withStyle(ChatFormatting.RED));
			return true;
		}
		if (!KamiWishGate.isUnlocked(unlockKey, KamiWorldFlags.activeUnlocks())) {
			player.sendSystemMessage(Component.translatable("wish.kamipath.locked").withStyle(ChatFormatting.RED));
			return true;
		}
		int level = DmzStats.level(player);
		if (!KamiWishGate.meetsLevel(levelRequirement, level)) {
			player.sendSystemMessage(Component.translatable("wish.kamipath.level_required", levelRequirement, level)
					.withStyle(ChatFormatting.RED));
			return true;
		}
		return false;
	}
}
