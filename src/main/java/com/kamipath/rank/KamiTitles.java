package com.kamipath.rank;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.kamipath.KamiPath;
import com.kamipath.config.KamiClientConfig;
import com.kamipath.config.KamiConfig;
import com.kamipath.network.KamiNetwork;
import com.kamipath.network.s2c.KamiTitleS2C;
import com.kamipath.seat.KamiSeatService;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Shows a player's Kami Path rank after their name ("Name, Kami-sama") in chat, above their head and in
 * the player list. The server decides the title; clients are told the title of every online player.
 */
@Mod.EventBusSubscriber(modid = KamiPath.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class KamiTitles {
	/** Client copy: player uuid -> title rank (1-5). Filled by {@link KamiTitleS2C}. */
	private static final Map<UUID, Integer> CLIENT_TITLES = new ConcurrentHashMap<>();

	private KamiTitles() {
	}

	/** The title rank the server shows for a player right now; 0 for none. */
	public static int titleRankOf(ServerPlayer player) {
		if (!KamiConfig.get().getShowRankInNames()) return RankRules.NONE;
		return RankRules.titleRank(KamiCapability.rank(player), KamiSeatService.isKami(player.server, player.getUUID()));
	}

	/**
	 * "Name, Title": the whole name in light green, the title in its own colour (the Kami's is Dragon Ball
	 * yellow). A colour the name already carries, such as a team colour, is kept.
	 */
	public static Component decorate(Component name, int titleRank) {
		if (titleRank <= RankRules.NONE) return name;
		return Component.empty().withStyle(Style.EMPTY.withColor(RankRules.NAME_COLOR))
				.append(name)
				.append(Component.literal(", "))
				.append(Component.translatable("title.kamipath." + titleRank)
						.withStyle(Style.EMPTY.withColor(RankRules.titleColor(titleRank))));
	}

	/** Re-applies a player's name everywhere after their rank or the seat changed. */
	public static void refresh(ServerPlayer player) {
		player.refreshDisplayName();
		player.refreshTabListName();
		KamiNetwork.sendAll(new KamiTitleS2C(player.getUUID(), titleRankOf(player)));
	}

	public static void setClientTitle(UUID player, int titleRank) {
		if (titleRank <= RankRules.NONE) CLIENT_TITLES.remove(player);
		else CLIENT_TITLES.put(player, titleRank);
	}

	public static void clearClientTitles() {
		CLIENT_TITLES.clear();
	}

	private static int titleRankFor(Player player) {
		if (player instanceof ServerPlayer serverPlayer) return titleRankOf(serverPlayer);
		// Client side: the viewer may have switched the titles off for their own screen.
		if (!KamiClientConfig.SHOW_TITLES.get()) return RankRules.NONE;
		return CLIENT_TITLES.getOrDefault(player.getUUID(), RankRules.NONE);
	}

	// LOW: after DragonMineZ has replaced the name of a fused player.
	@SubscribeEvent(priority = EventPriority.LOW)
	public static void onNameFormat(PlayerEvent.NameFormat event) {
		event.setDisplayname(decorate(event.getDisplayname(), titleRankFor(event.getEntity())));
	}

	@SubscribeEvent(priority = EventPriority.LOW)
	public static void onTabListNameFormat(PlayerEvent.TabListNameFormat event) {
		int titleRank = titleRankFor(event.getEntity());
		if (titleRank <= RankRules.NONE) return;
		Component name = event.getDisplayName() != null ? event.getDisplayName() : event.getEntity().getName();
		event.setDisplayName(decorate(name, titleRank));
	}

	@SubscribeEvent
	public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
		if (!(event.getEntity() instanceof ServerPlayer joined)) return;
		for (ServerPlayer other : joined.server.getPlayerList().getPlayers()) {
			if (other != joined) KamiNetwork.sendTo(joined, new KamiTitleS2C(other.getUUID(), titleRankOf(other)));
		}
		refresh(joined);
	}
}
