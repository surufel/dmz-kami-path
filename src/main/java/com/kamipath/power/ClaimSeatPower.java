package com.kamipath.power;

import com.kamipath.config.KamiServerConfig;
import com.kamipath.dmz.DmzStats;
import com.kamipath.seat.KamiSeatService;
import com.kamipath.seat.SuccessionRules;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Lets a Guardian Candidate who already finished the Ascension ceremony take the seat once it is free.
 * Without this, a Candidate whose ceremony reward was refused (seat taken at the time) could never ascend.
 */
public final class ClaimSeatPower implements KamiPower {
	public static final String ID = "claim_seat";
	public static final String CEREMONY_QUEST = "kami_ascension_ceremony";
	private static final KamiServerConfig.PowerConfig NO_COOLDOWN = KamiServerConfig.PowerConfig.none();

	@Override
	public String id() {
		return ID;
	}

	@Override
	public int minRank() {
		return 4;
	}

	@Override
	public boolean requiresTitle() {
		return false;
	}

	@Override
	public KamiServerConfig.PowerConfig config(KamiServerConfig config) {
		return NO_COOLDOWN;
	}

	@Override
	public Component use(ServerPlayer user, PowerContext ctx) {
		boolean ceremonyDone = DmzStats.get(user)
				.map(data -> data.getPlayerQuestData() != null && data.getPlayerQuestData().isQuestCompleted(CEREMONY_QUEST))
				.orElse(false);
		if (!ceremonyDone) return Component.translatable("power.kamipath.claim_seat.no_ceremony");
		if (!SuccessionRules.isEligibleTarget(DmzStats.race(user), com.kamipath.rank.KamiCapability.rank(user),
				DmzStats.level(user), DmzStats.alignment(user))) {
			return Component.translatable("message.kamipath.succession.ineligible");
		}
		return KamiSeatService.tryAscend(user) ? null : Component.translatable("message.kamipath.seat_taken");
	}
}
