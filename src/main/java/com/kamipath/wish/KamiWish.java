package com.kamipath.wish;

import java.util.List;

import com.dragonminez.common.wish.Wish;
import com.kamipath.seat.KamiSeatService;
import com.kamipath.seat.KamiWorldFlags;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Base for every addon wish type. The server-side gate lives here: a Kami wish is only granted while a
 * living, pure Kami holds the seat, no matter what the client sent.
 */
public abstract class KamiWish extends Wish {
	/** Optional {@code "unlock"} key from the wish file: the quest reward that makes this wish available. */
	private String unlock;

	protected KamiWish(String name, String description, String type) {
		super(name, description, type);
	}

	public String getUnlock() {
		return unlock;
	}

	@Override
	public final void grant(ServerPlayer player) {
		if (refuse(player, unlock)) return;
		grantKami(player);
	}

	@Override
	public final void grant(ServerPlayer wisher, List<ServerPlayer> targets) {
		if (refuse(wisher, unlock)) return;
		grantKami(wisher, targets);
	}

	protected abstract void grantKami(ServerPlayer player);

	protected void grantKami(ServerPlayer wisher, List<ServerPlayer> targets) {
		grantKami(wisher);
	}

	/**
	 * @return true (after telling the player) when no living, pure Kami backs the wish, or when that Kami
	 *         has not yet earned it.
	 */
	static boolean refuse(ServerPlayer player, String unlockKey) {
		if (!KamiSeatService.upgradeActive(player.server)) {
			player.sendSystemMessage(Component.translatable("wish.kamipath.no_kami").withStyle(ChatFormatting.RED));
			return true;
		}
		if (!KamiWishGate.isUnlocked(unlockKey, KamiWorldFlags.activeUnlocks())) {
			player.sendSystemMessage(Component.translatable("wish.kamipath.locked").withStyle(ChatFormatting.RED));
			return true;
		}
		return false;
	}
}
