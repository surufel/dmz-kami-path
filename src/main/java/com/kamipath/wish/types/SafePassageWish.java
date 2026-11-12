package com.kamipath.wish.types;

import java.util.ArrayList;
import java.util.List;

import com.kamipath.config.KamiConfig;
import com.kamipath.config.KamiServerConfig;
import com.kamipath.wish.KamiWish;
import com.kamipath.wish.WishChoices;
import com.mojang.datafixers.util.Pair;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;

/** One teleport to the nearest instance of a DragonMineZ landmark the wisher has already discovered. */
public final class SafePassageWish extends KamiWish {
	public static final String TYPE = "kamipath:safe_passage";
	public static final String KIND = "passage";
	private static final int SEARCH_RADIUS_CHUNKS = 100;

	public SafePassageWish(String name, String description) {
		super(name, description, TYPE);
	}

	@Override
	protected void grantKami(ServerPlayer player) {
		List<String> ids = new ArrayList<>();
		List<Component> labels = new ArrayList<>();
		for (KamiServerConfig.Passage passage : KamiConfig.get().getSafePassage()) {
			if (!discovered(player, passage) || passage.getStructure().length() > 64) continue;
			ids.add(passage.getStructure());
			labels.add(Component.literal(pretty(passage.getStructure())));
		}
		if (ids.isEmpty()) {
			player.sendSystemMessage(Component.translatable("wish.kamipath.safe_passage.none").withStyle(ChatFormatting.YELLOW));
			return;
		}
		WishChoices.open(player, KIND, ids, labels);
	}

	private static boolean discovered(ServerPlayer player, KamiServerConfig.Passage passage) {
		ResourceLocation id = ResourceLocation.tryParse(passage.getAdvancement());
		if (id == null) return false;
		Advancement advancement = player.server.getAdvancements().getAdvancement(id);
		return advancement != null && player.getAdvancements().getOrStartProgress(advancement).isDone();
	}

	private static String pretty(String structureId) {
		String path = structureId.contains(":") ? structureId.substring(structureId.indexOf(':') + 1) : structureId;
		StringBuilder out = new StringBuilder();
		for (String word : path.split("_")) {
			if (word.isEmpty()) continue;
			if (out.length() > 0) out.append(' ');
			out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
		}
		return out.toString();
	}

	public static Component onChoice(ServerPlayer player, String structureId) {
		KamiServerConfig.Passage chosen = null;
		for (KamiServerConfig.Passage passage : KamiConfig.get().getSafePassage()) {
			if (passage.getStructure().equals(structureId)) chosen = passage;
		}
		ResourceLocation id = ResourceLocation.tryParse(structureId);
		if (chosen == null || id == null || !discovered(player, chosen)) return Component.translatable("wish.kamipath.choice_invalid");

		ServerLevel level = player.serverLevel();
		var registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
		Holder<Structure> holder = registry.getHolder(ResourceKey.create(Registries.STRUCTURE, id)).orElse(null);
		if (holder == null) return Component.translatable("wish.kamipath.choice_invalid");
		Pair<BlockPos, Holder<Structure>> found = level.getChunkSource().getGenerator()
				.findNearestMapStructure(level, HolderSet.direct(holder), player.blockPosition(), SEARCH_RADIUS_CHUNKS, false);
		if (found == null) return Component.translatable("wish.kamipath.safe_passage.not_here");

		BlockPos pos = found.getFirst();
		level.getChunk(pos);
		int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ());
		player.teleportTo(level, pos.getX() + 0.5, y + 1.0, pos.getZ() + 0.5, player.getYRot(), player.getXRot());
		player.sendSystemMessage(Component.translatable("wish.kamipath.safe_passage.done", pretty(structureId))
				.withStyle(ChatFormatting.GOLD));
		return null;
	}
}
