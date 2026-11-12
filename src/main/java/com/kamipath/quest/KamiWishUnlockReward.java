package com.kamipath.quest;

import com.dragonminez.common.quest.QuestReward;
import com.kamipath.seat.KamiSeatData;
import com.kamipath.seat.KamiSeatService;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Teaches the player a group of Kami wishes (or the third wish). The unlock belongs to the player and
 * takes effect for the whole world while that player is a living, pure Kami.
 */
public final class KamiWishUnlockReward extends QuestReward {
	public static final String TYPE = "KAMI_WISH_UNLOCK";
	private final String key;

	public KamiWishUnlockReward(String key) {
		super(TYPE);
		this.key = key == null ? "" : key.trim();
	}

	public String getKey() {
		return key;
	}

	@Override
	public void giveReward(ServerPlayer player) {
		if (key.isEmpty()) return;
		if (KamiSeatData.get(player.server).addUnlock(player.getUUID(), key)) {
			player.sendSystemMessage(Component.translatable("message.kamipath.wish_unlocked", groupName(key))
					.withStyle(ChatFormatting.GOLD));
			KamiSeatService.broadcastWorldState(player.server);
		}
	}

	@Override
	public Component getDescription() {
		return Component.translatable("quest.kamipath.reward.wish_unlock", groupName(key));
	}

	public static Component groupName(String key) {
		return Component.translatableWithFallback("wishgroup.kamipath." + key, key);
	}
}
