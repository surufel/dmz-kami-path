package com.kamipath.wish;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;

import com.kamipath.network.KamiNetwork;
import com.kamipath.network.s2c.OpenChoiceS2C;
import com.kamipath.wish.types.RaceChangeWish;
import com.kamipath.wish.types.RestoreTechniqueWish;
import com.kamipath.wish.types.ReviveNamedWish;
import com.kamipath.wish.types.SafePassageWish;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Follow-up choices for wishes that need one (which race, which player...). A wish calls {@link #open};
 * the answer comes back through WishChoiceC2S, which consumes the single-use token before dispatching here.
 */
public final class WishChoices {
	public static final int MAX_OPTIONS = 200;

	/** Applies a choice. Returns {@code null} on success, or the reason it was rejected. */
	public interface Handler extends BiFunction<ServerPlayer, String, Component> {
	}

	private static final Map<String, Handler> HANDLERS = new ConcurrentHashMap<>();

	private WishChoices() {
	}

	public static void register(String kind, Handler handler) {
		HANDLERS.put(kind, handler);
	}

	public static Handler get(String kind) {
		return HANDLERS.get(kind);
	}

	public static void registerDefaults() {
		register(ReviveNamedWish.KIND, ReviveNamedWish::onChoice);
		register(RestoreTechniqueWish.KIND, RestoreTechniqueWish::onChoice);
		register(SafePassageWish.KIND, SafePassageWish::onChoice);
		register(RaceChangeWish.KIND, RaceChangeWish::onChoice);
	}

	/** Issues the token and opens the picker on the client. */
	public static void open(ServerPlayer player, String kind, List<String> optionIds, List<Component> labels) {
		int count = Math.min(Math.min(optionIds.size(), labels.size()), MAX_OPTIONS);
		PendingChoices.issue(player.getUUID(), kind, System.currentTimeMillis());
		KamiNetwork.sendTo(player, new OpenChoiceS2C(kind, optionIds.subList(0, count), labels.subList(0, count)));
	}
}
