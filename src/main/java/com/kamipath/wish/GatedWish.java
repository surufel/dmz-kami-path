package com.kamipath.wish;

import java.util.ArrayList;
import java.util.List;

import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.wish.Wish;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Wraps an ordinary DMZ wish (tps, item, revive...) listed in the Kami wish file, so it gets the same
 * gate as the addon's own wish types: a living Kami who has learned it, and the level it asks for.
 */
public final class GatedWish extends Wish {
	public static final String TYPE = "kamipath:gated";
	private final Wish inner;
	private final String unlock;
	private final Integer levelRequirement;

	public GatedWish(Wish inner, String unlock, int levelRequirement) {
		super(inner.getName(), inner.getDescription(), TYPE);
		this.inner = inner;
		this.unlock = unlock;
		this.levelRequirement = levelRequirement;
		setRepeatable(inner.isRepeatable());
	}

	public String getUnlock() {
		return unlock;
	}

	public int getLevelRequirement() {
		return levelRequirement == null ? 0 : Math.max(0, levelRequirement);
	}

	@Override
	public void grant(ServerPlayer player) {
		if (inner == null || KamiWish.refuse(player, unlock, getLevelRequirement())) return;
		inner.grant(player);
	}

	@Override
	public void grant(ServerPlayer wisher, List<ServerPlayer> targets) {
		if (inner == null || KamiWish.refuse(wisher, unlock, getLevelRequirement())) return;
		inner.grant(wisher, targets);
	}

	@Override
	public int getMaxTargets() {
		return inner == null ? 0 : inner.getMaxTargets();
	}

	@Override
	public List<Component> getTooltipExtras(StatsData data) {
		List<Component> extras = new ArrayList<>(inner == null ? List.of() : inner.getTooltipExtras(data));
		extras.addAll(KamiWish.levelTooltip(getLevelRequirement(), data));
		return extras;
	}
}
