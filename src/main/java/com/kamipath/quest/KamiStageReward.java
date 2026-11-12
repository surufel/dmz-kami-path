package com.kamipath.quest;

import com.dragonminez.common.quest.QuestReward;
import com.kamipath.rank.KamiCapability;
import com.kamipath.rank.RankRules;
import com.kamipath.seat.KamiSeatService;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Raises the player's Kami rank by exactly one step. Rank 5 goes through the seat rules. */
public final class KamiStageReward extends QuestReward {
	public static final String TYPE = "KAMI_STAGE";
	private final int rank;

	public KamiStageReward(int rank) {
		super(TYPE);
		this.rank = RankRules.clamp(rank);
	}

	public int getRank() {
		return rank;
	}

	@Override
	public void giveReward(ServerPlayer player) {
		int current = KamiCapability.rank(player);
		if (!RankRules.canAdvanceTo(current, rank)) return;
		if (rank >= RankRules.MAX) {
			if (!KamiSeatService.tryAscend(player)) {
				player.sendSystemMessage(Component.translatable("message.kamipath.seat_taken").withStyle(ChatFormatting.YELLOW));
			}
			return;
		}
		KamiCapability.get(player).ifPresent(data -> data.setRank(rank));
		KamiCapability.sync(player);
		player.sendSystemMessage(Component.translatable("message.kamipath.rank_up",
				Component.translatable("rank.kamipath." + rank)).withStyle(ChatFormatting.GREEN));
	}

	@Override
	public Component getDescription() {
		return Component.translatable("quest.kamipath.reward.stage", Component.translatable("rank.kamipath." + rank));
	}
}
