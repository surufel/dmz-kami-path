package com.kamipath.item;

import java.util.List;

import com.kamipath.client.ClientHooks;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

/**
 * The staff of the Guardian. It has no stats and no power depends on it; right-clicking with it opens the
 * Kami menu, selecting the player being looked at.
 */
public final class KamiStaffItem extends Item {
	public KamiStaffItem() {
		super(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		if (!level.isClientSide) return InteractionResultHolder.pass(player.getItemInHand(hand));
		// With right-click opening switched off the click is passed on, so it can still be used to block.
		Boolean opened = DistExecutor.unsafeCallWhenOn(Dist.CLIENT, () -> ClientHooks::openKamiMenuFromStaff);
		return Boolean.TRUE.equals(opened)
				? InteractionResultHolder.success(player.getItemInHand(hand))
				: InteractionResultHolder.pass(player.getItemInHand(hand));
	}

	@Override
	public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
		tooltip.add(Component.translatable("item.kamipath.kami_staff.tooltip").withStyle(ChatFormatting.GRAY));
		tooltip.add(Component.translatable("item.kamipath.kami_staff.tooltip.menu").withStyle(ChatFormatting.DARK_GREEN));
	}
}
