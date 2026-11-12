package com.kamipath.wish.types;

import com.kamipath.config.KamiConfig;
import com.kamipath.dmz.DmzStats;
import com.kamipath.init.KamiEffects;
import com.kamipath.wish.KamiWish;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;

/** Blesses every online player of GOOD alignment with a TP-gain bonus for a while. */
public final class DivineBoonWish extends KamiWish {
	public static final String TYPE = "kamipath:divine_boon";

	public DivineBoonWish(String name, String description) {
		super(name, description, TYPE);
	}

	@Override
	protected void grantKami(ServerPlayer player) {
		int minutes = KamiConfig.get().getDivineBoonMinutes();
		int blessed = 0;
		for (ServerPlayer online : player.server.getPlayerList().getPlayers()) {
			if (!DmzStats.isGood(online)) continue;
			online.addEffect(new MobEffectInstance(KamiEffects.DIVINE_BOON.get(), minutes * 60 * 20, 0, false, true, true));
			online.sendSystemMessage(Component.translatable("wish.kamipath.divine_boon.received", minutes).withStyle(ChatFormatting.GOLD));
			blessed++;
		}
		player.sendSystemMessage(Component.translatable("wish.kamipath.divine_boon.done", blessed));
	}
}
