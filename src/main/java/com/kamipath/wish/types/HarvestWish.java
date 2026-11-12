package com.kamipath.wish.types;

import java.util.Collections;

import com.kamipath.config.KamiConfig;
import com.kamipath.wish.KamiWish;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraftforge.registries.ForgeRegistries;

/** Instantly ripens crops (and DragonMineZ plants) around the summoning. */
public final class HarvestWish extends KamiWish {
	public static final String TYPE = "kamipath:harvest";
	private static final int VERTICAL_RANGE = 8;

	public HarvestWish(String name, String description) {
		super(name, description, TYPE);
	}

	@Override
	protected void grantKami(ServerPlayer player) {
		ServerLevel level = player.serverLevel();
		int radius = KamiConfig.get().getHarvestRadius();
		BlockPos center = player.blockPosition();
		int grown = 0;
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -VERTICAL_RANGE, -radius),
				center.offset(radius, VERTICAL_RANGE, radius))) {
			if (!level.hasChunkAt(pos)) continue;
			BlockState state = level.getBlockState(pos);
			if (state.isAir()) continue;
			BlockState ripe = ripen(state);
			if (ripe != null && ripe != state) {
				level.setBlock(pos.immutable(), ripe, Block.UPDATE_ALL);
				grown++;
			}
		}
		player.sendSystemMessage(Component.translatable("wish.kamipath.harvest.done", grown));
	}

	private static BlockState ripen(BlockState state) {
		Block block = state.getBlock();
		if (block instanceof CropBlock crop) return crop.getStateForAge(crop.getMaxAge());
		var id = ForgeRegistries.BLOCKS.getKey(block);
		boolean dmzPlant = id != null && id.getNamespace().equals("dragonminez");
		if (!dmzPlant && !(block instanceof BonemealableBlock)) return null;
		for (Property<?> property : state.getProperties()) {
			if (property instanceof IntegerProperty age && age.getName().equals("age")) {
				return state.setValue(age, Collections.max(age.getPossibleValues()));
			}
		}
		return null;
	}
}
