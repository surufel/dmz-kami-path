package com.kamipath.power;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.dragonminez.common.dragonball.DragonBallDefinitions;
import com.dragonminez.common.dragonball.DragonBallSetDefinition;
import com.dragonminez.server.events.DragonBallsHandler;
import com.dragonminez.server.world.data.DragonBallSavedData;
import com.kamipath.config.KamiServerConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.items.ItemHandlerHelper;

/**
 * Calls Earth's Dragon Balls to the Kami. Only balls lying in the world are taken (one per star);
 * balls carried by players are left alone and reported as missing.
 */
public final class ReunitePower implements KamiPower {
	public static final String ID = "reunite";

	@Override
	public String id() {
		return ID;
	}

	@Override
	public int minRank() {
		return 5;
	}

	@Override
	public boolean requiresTitle() {
		return true;
	}

	@Override
	public KamiServerConfig.PowerConfig config(KamiServerConfig config) {
		return config.getReunite();
	}

	@Override
	public Component use(ServerPlayer user, PowerContext ctx) {
		DragonBallSetDefinition definition = DragonBallDefinitions.getBallSet(KiLocatePower.EARTH_SET);
		if (definition == null) return Component.translatable("power.kamipath.no_balls");
		ServerLevel level = DragonBallsHandler.getHomeLevel(user.server, definition);
		if (level == null) return Component.translatable("power.kamipath.no_balls");
		DragonBallSavedData data = DragonBallSavedData.get(level);

		Map<Integer, List<BlockPos>> active = new HashMap<>();
		for (int star = 1; star <= ReuniteRules.STARS; star++) {
			active.put(star, new ArrayList<>(data.getActiveBalls(KiLocatePower.EARTH_SET, star)));
		}
		ReuniteRules.ReunitePlan<BlockPos> plan = ReuniteRules.plan(active);

		List<Integer> collected = new ArrayList<>();
		List<Integer> missing = new ArrayList<>(plan.missing());
		for (Map.Entry<Integer, BlockPos> entry : plan.take().entrySet()) {
			int star = entry.getKey();
			BlockPos pos = entry.getValue();
			Block expected = definition.getBlockForStar(star);
			// getBlockState loads the chunk; the ball is only taken if the tracked block is really there.
			if (expected == null || !level.getBlockState(pos).is(expected)) {
				missing.add(star);
				continue;
			}
			// Removing the block runs DMZ's own onRemove bookkeeping, so its tracking stays consistent.
			level.removeBlock(pos, false);
			ItemHandlerHelper.giveItemToPlayer(user, new ItemStack(expected));
			collected.add(star);
		}
		if (collected.isEmpty()) return Component.translatable("power.kamipath.reunite.none");
		missing.sort(Integer::compareTo);
		user.sendSystemMessage(missing.isEmpty()
				? Component.translatable("power.kamipath.reunite.all")
				: Component.translatable("power.kamipath.reunite.some", collected.toString(), missing.toString()));
		return null;
	}
}
