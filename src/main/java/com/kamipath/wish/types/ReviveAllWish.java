package com.kamipath.wish.types;

import java.util.UUID;

import com.kamipath.seat.KamiSeatData;
import com.kamipath.wish.KamiWish;
import com.kamipath.wish.WishEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Brings back every dead player. Offline players are revived the next time they log in (if still dead). */
public final class ReviveAllWish extends KamiWish {
	public static final String TYPE = "kamipath:revive_all";

	public ReviveAllWish(String name, String description) {
		super(name, description, TYPE);
	}

	@Override
	protected void grantKami(ServerPlayer player) {
		MinecraftServer server = player.server;
		int revived = 0;
		for (ServerPlayer online : server.getPlayerList().getPlayers()) {
			if (WishEvents.reviveIfDead(online, true)) revived++;
		}
		KamiSeatData data = KamiSeatData.get(server);
		for (UUID known : data.knownPlayers().keySet()) {
			if (server.getPlayerList().getPlayer(known) == null) data.addPendingRevive(known);
		}
		server.getPlayerList().broadcastSystemMessage(
				Component.translatable("wish.kamipath.revive_all.done", revived).withStyle(ChatFormatting.GOLD), false);
	}
}
