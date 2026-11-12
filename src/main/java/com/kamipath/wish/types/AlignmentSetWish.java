package com.kamipath.wish.types;

import com.kamipath.dmz.DmzStats;
import com.kamipath.seat.KamiSeatService;
import com.kamipath.wish.KamiWish;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Sets the wisher's alignment to a fixed value (0-100) from the wish file's {@code value} field. */
public final class AlignmentSetWish extends KamiWish {
	public static final String TYPE = "kamipath:alignment_set";
	private final Integer value;

	public AlignmentSetWish(String name, String description, int value) {
		super(name, description, TYPE);
		this.value = value;
	}

	@Override
	protected void grantKami(ServerPlayer player) {
		int target = Math.max(0, Math.min(100, value != null ? value : 50));
		DmzStats.get(player).ifPresent(data -> data.getResources().setAlignment(target));
		DmzStats.sync(player);
		KamiSeatService.refresh(player);
		player.sendSystemMessage(Component.translatable("wish.kamipath.alignment.done", DmzStats.alignment(player))
				.withStyle(ChatFormatting.GOLD));
	}
}
