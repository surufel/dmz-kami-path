package com.kamipath.power;

import java.util.ArrayList;
import java.util.List;

import com.kamipath.config.KamiConfig;
import com.kamipath.config.KamiServerConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.registries.ForgeRegistries;

/** Materializes any real DMZ outfit set (unless the server denies it) for the Kami or a nearby player. */
public final class CreateClothingPower implements KamiPower {
	public static final String ID = "create_clothing";
	private static final String DMZ = "dragonminez";
	private static volatile List<String> allSets;

	/** Every DragonMineZ outfit set the server allows, sorted by id. */
	public static List<String> availableSets() {
		List<String> sets = allSets;
		if (sets == null) {
			List<String> paths = new ArrayList<>();
			for (ResourceLocation id : ForgeRegistries.ITEMS.getKeys()) {
				if (id.getNamespace().equals(DMZ) && ForgeRegistries.ITEMS.getValue(id) instanceof ArmorItem) paths.add(id.getPath());
			}
			sets = ClothingSets.from(paths, List.of());
			allSets = sets;
		}
		List<String> denied = KamiConfig.get().getClothingDenyList();
		return denied.isEmpty() ? sets : sets.stream().filter(set -> !denied.contains(set)).toList();
	}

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
		return config.getCreateClothing();
	}

	@Override
	public Component use(ServerPlayer user, PowerContext ctx) {
		String set = ctx.arg();
		if (!ResourceLocation.isValidPath(set) || !availableSets().contains(set)) {
			return Component.translatable("power.kamipath.unknown_set");
		}
		ServerPlayer receiver = ctx.targetOr(user);
		int given = 0;
		for (String piece : ClothingSets.PIECES) {
			// Some DMZ sets have no helmet; missing pieces are simply skipped.
			Item item = ForgeRegistries.ITEMS.getValue(ResourceLocation.fromNamespaceAndPath(DMZ, set + "_" + piece));
			if (item == null || item == Items.AIR) continue;
			ItemHandlerHelper.giveItemToPlayer(receiver, new ItemStack(item));
			given++;
		}
		if (given == 0) return Component.translatable("power.kamipath.unknown_set");
		if (receiver != user) {
			receiver.sendSystemMessage(Component.translatable("power.kamipath.create_clothing.received", user.getDisplayName()));
		}
		return null;
	}
}
