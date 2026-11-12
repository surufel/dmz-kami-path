package com.kamipath.power;

import com.dragonminez.common.config.ConfigManager;
import com.dragonminez.common.init.MainItems;
import com.dragonminez.common.init.item.WeightItem;
import com.kamipath.config.KamiConfig;
import com.kamipath.config.KamiServerConfig;
import com.kamipath.dmz.DmzActions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemHandlerHelper;

/** Materializes a real DMZ training weight. The heaviest weight allowed grows with rank; the server clamps it. */
public final class CreateWeightsPower implements KamiPower {
	public static final String ID = "create_weights";

	@Override
	public String id() {
		return ID;
	}

	@Override
	public int minRank() {
		return 3;
	}

	@Override
	public boolean requiresTitle() {
		return false;
	}

	@Override
	public KamiServerConfig.PowerConfig config(KamiServerConfig config) {
		return config.getCreateWeights();
	}

	/** DMZ's own cap on requestable weight (gravity.maxWeightRequestable). */
	public static int weightCap() {
		return Math.max(1, ConfigManager.getServerConfig().getGravity().getMaxWeightRequestable().intValue());
	}

	public static int maxWeightFor(int rank) {
		return WeightRules.maxFor(rank, weightCap(), KamiConfig.get().getWeightRankShares());
	}

	@Override
	public Component use(ServerPlayer user, PowerContext ctx) {
		Item item = switch (ctx.arg()) {
			case "turtle_shell" -> MainItems.WEIGHT_TURTLE_SHELL.get();
			case "workout_weights" -> MainItems.WORKOUT_WEIGHTS.get();
			case "piccolo_cape" -> MainItems.WEIGHT_PICCOLO_CAPE.get();
			default -> null;
		};
		if (item == null) return Component.translatable("power.kamipath.unknown_weight");
		int rank = com.kamipath.rank.KamiCapability.rank(user);
		int max = maxWeightFor(rank);
		if (max <= 0) return Component.translatable("power.kamipath.locked_rank");
		int weight = WeightRules.clamp(ctx.value(), max);
		if (!DmzActions.spendKi(user, WeightRules.kiCostFraction(weight, weightCap()))) {
			return Component.translatable("power.kamipath.no_ki");
		}
		ItemStack stack = new ItemStack(item);
		WeightItem.setWeight(stack, weight);
		ServerPlayer receiver = ctx.targetOr(user);
		ItemHandlerHelper.giveItemToPlayer(receiver, stack);
		if (receiver != user) {
			receiver.sendSystemMessage(Component.translatable("power.kamipath.create_weights.received", user.getDisplayName()));
		}
		return null;
	}
}
