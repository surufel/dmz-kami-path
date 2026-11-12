package com.kamipath.item;

import java.util.List;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.kamipath.client.ClientHooks;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

/**
 * The staff of the Guardian. It hits like DragonMineZ's Power Pole (the same attack damage and attack
 * speed, nothing else of it) and no power depends on it; right-clicking with it opens the Kami menu,
 * selecting the player being looked at.
 */
public final class KamiStaffItem extends Item {
	/** The Power Pole's numbers: PowerPoleItem is a WeaponItem(64, -2.0f, ...) on a tier that adds no damage. */
	public static final double ATTACK_DAMAGE = 64.0;
	public static final double ATTACK_SPEED = -2.0;

	private final Multimap<Attribute, AttributeModifier> attributes;

	public KamiStaffItem() {
		super(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
		this.attributes = ImmutableMultimap.<Attribute, AttributeModifier>builder()
				.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier",
						ATTACK_DAMAGE, AttributeModifier.Operation.ADDITION))
				.put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Weapon modifier",
						ATTACK_SPEED, AttributeModifier.Operation.ADDITION))
				.build();
	}

	@Override
	public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
		return slot == EquipmentSlot.MAINHAND ? attributes : super.getDefaultAttributeModifiers(slot);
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
