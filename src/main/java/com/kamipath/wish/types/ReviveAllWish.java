package com.kamipath.wish.types;

import java.util.UUID;

import com.kamipath.dmz.DmzStats;
import com.kamipath.rank.AlignmentRules;
import com.kamipath.seat.KamiSeatData;
import com.kamipath.wish.KamiWish;
import com.kamipath.wish.WishEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Brings back every dead player of one alignment group: {@code "alignment": "good_neutral"} or
 * {@code "evil"} in the wish file (anything else revives everyone). Offline players are revived the next
 * time they log in, if they are still dead and still belong to the group.
 */
public final class ReviveAllWish extends KamiWish {
	public static final String TYPE = "kamipath:revive_all";

	private final String alignment;

	public ReviveAllWish(String name, String description, String alignment) {
		super(name, description, TYPE);
		this.alignment = alignment;
	}

	public String getAlignmentGroup() {
		return alignment == null ? AlignmentRules.GROUP_ALL : alignment;
	}

	@Override
	protected void grantKami(ServerPlayer player) {
		MinecraftServer server = player.server;
		String group = getAlignmentGroup();
		int revived = 0;
		for (ServerPlayer online : server.getPlayerList().getPlayers()) {
			if (!AlignmentRules.inGroup(group, DmzStats.alignment(online))) continue;
			if (WishEvents.reviveIfDead(online, true)) revived++;
		}
		KamiSeatData data = KamiSeatData.get(server);
		for (UUID known : data.knownPlayers().keySet()) {
			if (server.getPlayerList().getPlayer(known) == null) data.addPendingRevive(known, group);
		}
		String key = AlignmentRules.GROUP_EVIL.equals(group) ? "wish.kamipath.revive_all.done.evil"
				: AlignmentRules.GROUP_GOOD_NEUTRAL.equals(group) ? "wish.kamipath.revive_all.done.good_neutral"
				: "wish.kamipath.revive_all.done";
		// Only the wisher is told (each revived player gets their own line): wishes are not announced.
		player.sendSystemMessage(Component.translatable(key, revived).withStyle(ChatFormatting.GOLD));
	}
}
