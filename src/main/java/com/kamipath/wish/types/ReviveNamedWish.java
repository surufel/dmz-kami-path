package com.kamipath.wish.types;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.kamipath.dmz.DmzStats;
import com.kamipath.rank.AlignmentRules;
import com.kamipath.seat.KamiSeatData;
import com.kamipath.wish.KamiWish;
import com.kamipath.wish.WishChoices;
import com.kamipath.wish.WishEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Revives one chosen player: now if they are online and dead, or on their next login if they are offline. */
public final class ReviveNamedWish extends KamiWish {
	public static final String TYPE = "kamipath:revive_named";
	public static final String KIND = "revive";

	public ReviveNamedWish(String name, String description) {
		super(name, description, TYPE);
	}

	@Override
	protected void grantKami(ServerPlayer player) {
		MinecraftServer server = player.server;
		List<Map.Entry<UUID, String>> candidates = new ArrayList<>();
		for (Map.Entry<UUID, String> known : KamiSeatData.get(server).knownPlayers().entrySet()) {
			ServerPlayer online = server.getPlayerList().getPlayer(known.getKey());
			if (online == null || !DmzStats.isAlive(online)) candidates.add(known);
		}
		if (candidates.isEmpty()) {
			player.sendSystemMessage(Component.translatable("wish.kamipath.revive_named.nobody").withStyle(ChatFormatting.YELLOW));
			return;
		}
		candidates.sort(Map.Entry.comparingByValue(Comparator.comparing(String::toLowerCase)));
		List<String> ids = new ArrayList<>();
		List<Component> labels = new ArrayList<>();
		for (Map.Entry<UUID, String> candidate : candidates) {
			boolean online = server.getPlayerList().getPlayer(candidate.getKey()) != null;
			ids.add(candidate.getKey().toString());
			labels.add(Component.translatable(online ? "wish.kamipath.revive_named.online" : "wish.kamipath.revive_named.offline",
					candidate.getValue()));
		}
		WishChoices.open(player, KIND, ids, labels);
	}

	public static Component onChoice(ServerPlayer wisher, String choice) {
		UUID uuid;
		try {
			uuid = UUID.fromString(choice);
		} catch (IllegalArgumentException e) {
			return Component.translatable("wish.kamipath.choice_invalid");
		}
		MinecraftServer server = wisher.server;
		KamiSeatData data = KamiSeatData.get(server);
		String name = data.knownPlayers().get(uuid);
		if (name == null) return Component.translatable("wish.kamipath.choice_invalid");
		ServerPlayer online = server.getPlayerList().getPlayer(uuid);
		if (online != null) {
			if (!WishEvents.reviveIfDead(online, true)) return Component.translatable("wish.kamipath.revive_named.alive", name);
			wisher.sendSystemMessage(Component.translatable("wish.kamipath.revive_named.done", name).withStyle(ChatFormatting.GOLD));
		} else {
			data.addPendingRevive(uuid, AlignmentRules.GROUP_ALL);
			wisher.sendSystemMessage(Component.translatable("wish.kamipath.revive_named.queued", name).withStyle(ChatFormatting.GOLD));
		}
		return null;
	}
}
