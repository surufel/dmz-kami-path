package com.kamipath.network.c2s;

import java.util.function.Supplier;

import com.dragonminez.common.network.PacketRateLimiter;
import com.kamipath.wish.PendingChoices;
import com.kamipath.wish.WishChoices;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/**
 * The player's answer to a wish follow-up. It is only honoured if the server issued a matching,
 * unexpired, unused token when the wish was granted; the handler then validates the choice itself.
 */
public record WishChoiceC2S(String kind, String choice) {
	public static void encode(WishChoiceC2S msg, FriendlyByteBuf buf) {
		buf.writeUtf(msg.kind, 16);
		buf.writeUtf(msg.choice, 64);
	}

	public static WishChoiceC2S decode(FriendlyByteBuf buf) {
		return new WishChoiceC2S(buf.readUtf(16), buf.readUtf(64));
	}

	public static void handle(WishChoiceC2S msg, Supplier<NetworkEvent.Context> ctx) {
		ctx.get().enqueueWork(() -> {
			ServerPlayer player = ctx.get().getSender();
			if (player == null) return;
			if (!PacketRateLimiter.allow(player.getUUID(), "kamipath_choice", player.server.getTickCount(), 10)) return;
			WishChoices.Handler handler = WishChoices.get(msg.kind);
			long now = System.currentTimeMillis();
			if (handler == null || !PendingChoices.consume(player.getUUID(), msg.kind, now)) {
				player.sendSystemMessage(Component.translatable("wish.kamipath.choice_expired").withStyle(ChatFormatting.RED));
				return;
			}
			Component failure;
			try {
				failure = handler.apply(player, msg.choice);
			} catch (RuntimeException e) {
				com.kamipath.KamiPath.LOGGER.error("Kami Path: wish choice '{}' failed", msg.kind, e);
				failure = Component.translatable("wish.kamipath.choice_failed");
			}
			if (failure != null) {
				// The wish was not applied, so the player keeps their (still time-limited) right to choose again.
				PendingChoices.issue(player.getUUID(), msg.kind, now);
				player.sendSystemMessage(failure.copy().withStyle(ChatFormatting.RED));
			}
		});
		ctx.get().setPacketHandled(true);
	}
}
