package com.kamipath.power;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.dragonminez.common.dragonball.DragonBallDefinitions;
import com.dragonminez.common.dragonball.DragonBallSetDefinition;
import com.dragonminez.server.events.DragonBallsHandler;
import com.dragonminez.server.world.data.DragonBallSavedData;
import com.kamipath.config.KamiServerConfig;
import com.kamipath.dmz.DmzActions;
import com.kamipath.hook.MixinHealth;
import com.kamipath.mixin.DragonBallsHandlerInvoker;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.items.ItemHandlerHelper;

/**
 * Calls Earth's Dragon Balls to the Kami, one per star, from anywhere in the world: balls already lying
 * somewhere (in any dimension) and balls DragonMineZ has scattered but not placed yet because nobody has
 * been near them. Balls carried by players are left alone and reported as missing.
 */
public final class ReunitePower implements KamiPower {
	public static final String ID = "reunite";
	private static final int MAX_AWAKEN_TRIES = 3;

	/** A ball's place: balls set down by players may lie in any dimension. */
	private record Spot(ServerLevel level, BlockPos pos) {
	}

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
		ServerLevel home = DragonBallsHandler.getHomeLevel(user.server, definition);
		if (home == null) return Component.translatable("power.kamipath.no_balls");

		Map<Integer, List<Spot>> placed = new HashMap<>();
		Map<Integer, List<Spot>> unplaced = new HashMap<>();
		for (int star = 1; star <= ReuniteRules.STARS; star++) {
			placed.put(star, placedSpots(user, home, star));
			List<Spot> spots = new ArrayList<>();
			for (BlockPos target : DragonBallSavedData.get(home).getPendingBalls(KiLocatePower.EARTH_SET, star)) {
				spots.add(new Spot(home, target));
			}
			unplaced.put(star, spots);
		}
		ReuniteRules.ReunitePlan<Spot> plan = ReuniteRules.plan(placed, unplaced);

		Map<Integer, Spot> take = new TreeMap<>(plan.take());
		List<Integer> missing = new ArrayList<>(plan.missing());
		for (Map.Entry<Integer, List<Spot>> entry : plan.awaken().entrySet()) {
			Spot awakened = awaken(definition, entry.getKey(), entry.getValue());
			if (awakened != null) take.put(entry.getKey(), awakened);
			else missing.add(entry.getKey());
		}

		List<Integer> collected = new ArrayList<>();
		for (Map.Entry<Integer, Spot> entry : take.entrySet()) {
			int star = entry.getKey();
			Spot spot = entry.getValue();
			Block expected = definition.getBlockForStar(star);
			// getBlockState loads the chunk; the ball is only taken if the tracked block is really there.
			if (expected == null || !spot.level().getBlockState(spot.pos()).is(expected)) {
				missing.add(star);
				continue;
			}
			// Removing the block runs DMZ's own onRemove bookkeeping, so its tracking stays consistent.
			spot.level().removeBlock(spot.pos(), false);
			ItemHandlerHelper.giveItemToPlayer(user, new ItemStack(expected));
			collected.add(star);
		}
		if (collected.isEmpty()) return Component.translatable("power.kamipath.reunite.none");
		missing.sort(Integer::compareTo);
		if (ReuniteRules.drainsKi(collected.size())) DmzActions.drainKi(user);
		user.sendSystemMessage(missing.isEmpty()
				? Component.translatable("power.kamipath.reunite.all").withStyle(ChatFormatting.GOLD)
				: Component.translatable("power.kamipath.reunite.some", collected.toString(), missing.toString()));
		return null;
	}

	/** Every placed ball of a star: the set's home dimension first, then wherever players set one down. */
	private static List<Spot> placedSpots(ServerPlayer user, ServerLevel home, int star) {
		List<Spot> spots = new ArrayList<>();
		for (BlockPos pos : DragonBallSavedData.get(home).getActiveBalls(KiLocatePower.EARTH_SET, star)) {
			spots.add(new Spot(home, pos));
		}
		for (ServerLevel level : user.server.getAllLevels()) {
			if (level == home) continue;
			for (BlockPos pos : DragonBallSavedData.get(level).getActiveBalls(KiLocatePower.EARTH_SET, star)) {
				spots.add(new Spot(level, pos));
			}
		}
		return spots;
	}

	/**
	 * A ball far from every player is only a spot DragonMineZ has assigned: it places the block when that
	 * chunk loads. Load the chunk and let DMZ place the ball now, so it can be called like the others.
	 */
	private static Spot awaken(DragonBallSetDefinition definition, int star, List<Spot> spots) {
		if (!MixinHealth.isEnabled(MixinHealth.BALL_PLACEMENT)) return null;
		int tries = 0;
		for (Spot spot : spots) {
			if (tries++ >= MAX_AWAKEN_TRIES) break;
			try {
				spot.level().getChunk(spot.pos().getX() >> 4, spot.pos().getZ() >> 4);
				DragonBallsHandlerInvoker.kamipath$generateBallSafely(spot.level(), definition, star, spot.pos());
			} catch (Throwable t) {
				MixinHealth.markFailed(MixinHealth.BALL_PLACEMENT, t);
				return null;
			}
			List<BlockPos> now = DragonBallSavedData.get(spot.level()).getActiveBalls(KiLocatePower.EARTH_SET, star);
			if (!now.isEmpty()) return new Spot(spot.level(), now.get(0));
		}
		return null;
	}
}
