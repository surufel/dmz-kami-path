package com.kamipath.wish;

import java.util.List;

import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.wish.Wish;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Wraps an ordinary DMZ wish (tps, item, revive...) listed in the Kami wish file, so it gets the same
 * "needs a living Kami" gate as the addon's own wish types.
 */
public final class GatedWish extends Wish {
	public static final String TYPE = "kamipath:gated";
	private final Wish inner;
	private final String unlock;

	public GatedWish(Wish inner, String unlock) {
		super(inner.getName(), inner.getDescription(), TYPE);
		this.inner = inner;
		this.unlock = unlock;
		setRepeatable(inner.isRepeatable());
	}

	public String getUnlock() {
		return unlock;
	}

	@Override
	public void grant(ServerPlayer player) {
		if (inner == null || KamiWish.refuse(player, unlock)) return;
		inner.grant(player);
	}

	@Override
	public void grant(ServerPlayer wisher, List<ServerPlayer> targets) {
		if (inner == null || KamiWish.refuse(wisher, unlock)) return;
		inner.grant(wisher, targets);
	}

	@Override
	public int getMaxTargets() {
		return inner == null ? 0 : inner.getMaxTargets();
	}

	@Override
	public List<Component> getTooltipExtras(StatsData data) {
		return inner == null ? List.of() : inner.getTooltipExtras(data);
	}
}
