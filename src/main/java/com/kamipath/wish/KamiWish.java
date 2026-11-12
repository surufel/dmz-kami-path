package com.kamipath.wish;

import java.util.List;

import com.dragonminez.common.wish.Wish;
import com.kamipath.seat.KamiSeatService;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Base for every addon wish type. The server-side gate lives here: a Kami wish is only granted while a
 * living, pure Kami holds the seat, no matter what the client sent.
 */
public abstract class KamiWish extends Wish {
	protected KamiWish(String name, String description, String type) {
		super(name, description, type);
	}

	@Override
	public final void grant(ServerPlayer player) {
		if (refuse(player)) return;
		grantKami(player);
	}

	@Override
	public final void grant(ServerPlayer wisher, List<ServerPlayer> targets) {
		if (refuse(wisher)) return;
		grantKami(wisher, targets);
	}

	protected abstract void grantKami(ServerPlayer player);

	protected void grantKami(ServerPlayer wisher, List<ServerPlayer> targets) {
		grantKami(wisher);
	}

	/** @return true (after telling the player) when no living, pure Kami backs the wish. */
	static boolean refuse(ServerPlayer player) {
		if (KamiSeatService.upgradeActive(player.server)) return false;
		player.sendSystemMessage(Component.translatable("wish.kamipath.no_kami").withStyle(ChatFormatting.RED));
		return true;
	}
}
