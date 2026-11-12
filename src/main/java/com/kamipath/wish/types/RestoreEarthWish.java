package com.kamipath.wish.types;

import java.util.List;

import com.kamipath.config.KamiConfig;
import com.kamipath.wish.CrownRules;
import com.kamipath.wish.KamiWish;
import com.kamipath.wish.TerrainRestorer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Heals the land around the summoning: destroyed ground is put back (see {@link TerrainRestorer}), and
 * on top of that clear skies, a new dawn, bare dirt turned back to grass, a few flowers, and thin tree
 * crowns filled in.
 */
public final class RestoreEarthWish extends KamiWish {
	public static final String TYPE = "kamipath:restore_earth";
	private static final List<Block> FLOWERS = List.of(Blocks.DANDELION, Blocks.POPPY, Blocks.AZURE_BLUET,
			Blocks.OXEYE_DAISY, Blocks.CORNFLOWER);

	public RestoreEarthWish(String name, String description) {
		super(name, description, TYPE);
	}

	@Override
	protected void grantKami(ServerPlayer player) {
		ServerLevel level = player.serverLevel();
		level.setWeatherParameters(24000, 0, false, false);
		long day = level.getDayTime();
		level.setDayTime(day - (day % 24000L) + 24000L);

		int radius = KamiConfig.get().getRestoreEarthRadius();
		BlockPos center = player.blockPosition();
		// The ground comes back over the next moments, a few chunks per tick.
		TerrainRestorer.schedule(level, center, radius);
		RandomSource random = level.getRandom();
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		for (int dx = -radius; dx <= radius; dx++) {
			for (int dz = -radius; dz <= radius; dz++) {
				if (dx * dx + dz * dz > radius * radius) continue;
				int x = center.getX() + dx;
				int z = center.getZ() + dz;
				if (!level.hasChunkAt(cursor.set(x, center.getY(), z))) continue;
				int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
				int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
				regrowGround(level, cursor.set(x, ground - 1, z), random);
				for (int y = ground; y < top; y++) {
					cursor.set(x, y, z);
					if (level.getBlockState(cursor).is(BlockTags.LOGS)) fillCrown(level, cursor.immutable());
				}
			}
		}
		// Only the wisher is told: wishes are not announced to the server.
		player.sendSystemMessage(Component.translatable("wish.kamipath.restore_earth.done").withStyle(ChatFormatting.GOLD));
	}

	private static void regrowGround(ServerLevel level, BlockPos ground, RandomSource random) {
		BlockPos above = ground.above();
		if (!level.canSeeSky(above)) return;
		BlockState state = level.getBlockState(ground);
		if (state.is(Blocks.DIRT) || state.is(Blocks.COARSE_DIRT)) {
			level.setBlock(ground, Blocks.GRASS_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
		} else if (state.is(Blocks.GRASS_BLOCK) && level.isEmptyBlock(above) && random.nextFloat() < 0.05f) {
			level.setBlock(above, FLOWERS.get(random.nextInt(FLOWERS.size())).defaultBlockState(), Block.UPDATE_ALL);
		}
	}

	/** Fills air next to a log, but only on trees that still have leaves nearby (copies that leaf type). */
	private static void fillCrown(ServerLevel level, BlockPos log) {
		BlockState leaf = null;
		for (BlockPos near : BlockPos.betweenClosed(log.offset(-2, -2, -2), log.offset(2, 2, 2))) {
			BlockState state = level.getBlockState(near);
			if (state.getBlock() instanceof LeavesBlock) {
				leaf = state;
				break;
			}
		}
		if (leaf == null) return;
		BlockState fill = leaf.getBlock().defaultBlockState();
		if (fill.hasProperty(LeavesBlock.DISTANCE)) fill = fill.setValue(LeavesBlock.DISTANCE, 1);
		// Decide first, place afterwards, so a freshly placed leaf never makes its neighbour look like a hole.
		java.util.List<BlockPos> holes = new java.util.ArrayList<>();
		for (BlockPos near : BlockPos.betweenClosed(log.offset(-2, -1, -2), log.offset(2, 2, 2))) {
			if (level.isEmptyBlock(near) && CrownRules.shouldFill(leafNeighbours(level, near))) holes.add(near.immutable());
		}
		for (BlockPos hole : holes) level.setBlock(hole, fill, Block.UPDATE_ALL);
	}

	private static int leafNeighbours(ServerLevel level, BlockPos pos) {
		int count = 0;
		for (net.minecraft.core.Direction direction : net.minecraft.core.Direction.values()) {
			if (level.getBlockState(pos.relative(direction)).getBlock() instanceof LeavesBlock) count++;
		}
		return count;
	}
}
