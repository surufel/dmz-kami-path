package com.kamipath.power;

import java.util.List;

import com.kamipath.config.KamiConfig;
import com.kamipath.config.KamiServerConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.registries.ForgeRegistries;

/** Materializes a real DMZ outfit set (from the server allow-list) for the Kami or a nearby player. */
public final class CreateClothingPower implements KamiPower {
	public static final String ID = "create_clothing";
	private static final List<String> PIECES = List.of("helmet", "chestplate", "leggings", "boots");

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
		if (!KamiConfig.get().getClothingAllowList().contains(set) || !ResourceLocation.isValidPath(set)) {
			return Component.translatable("power.kamipath.unknown_set");
		}
		ServerPlayer receiver = ctx.targetOr(user);
		int given = 0;
		for (String piece : PIECES) {
			// Some DMZ sets have no helmet; missing pieces are simply skipped.
			Item item = ForgeRegistries.ITEMS.getValue(ResourceLocation.fromNamespaceAndPath("dragonminez", set + "_" + piece));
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
