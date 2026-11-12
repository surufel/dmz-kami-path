package com.kamipath.network.c2s;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import com.dragonminez.common.network.PacketRateLimiter;
import com.kamipath.seat.KamiSeatService;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/**
 * Succession: a Kami offers the title to a player ({@code target} set), or a player answers an offer
 * ({@code target} empty, {@code accept} true/false). All eligibility is re-checked by KamiSeatService.
 */
public record SuccessionC2S(Optional<UUID> target, boolean accept) {
	public static void encode(SuccessionC2S msg, FriendlyByteBuf buf) {
		buf.writeOptional(msg.target, FriendlyByteBuf::writeUUID);
		buf.writeBoolean(msg.accept);
	}

	public static SuccessionC2S decode(FriendlyByteBuf buf) {
		return new SuccessionC2S(buf.readOptional(FriendlyByteBuf::readUUID), buf.readBoolean());
	}

	public static void handle(SuccessionC2S msg, Supplier<NetworkEvent.Context> ctx) {
		ctx.get().enqueueWork(() -> {
			ServerPlayer player = ctx.get().getSender();
			if (player == null) return;
			if (!PacketRateLimiter.allow(player.getUUID(), "kamipath_succession", player.server.getTickCount(), 20)) return;
			Component failure;
			if (msg.target.isPresent()) {
				ServerPlayer target = player.server.getPlayerList().getPlayer(msg.target.get());
				failure = target == null
						? Component.translatable("power.kamipath.no_target")
						: KamiSeatService.offer(player, target);
				if (failure == null) {
					player.sendSystemMessage(Component.translatable("message.kamipath.succession.sent", target.getDisplayName()));
				}
			} else if (msg.accept) {
				failure = KamiSeatService.accept(player);
			} else {
				KamiSeatService.decline(player);
				failure = null;
			}
			if (failure != null) player.sendSystemMessage(failure.copy().withStyle(ChatFormatting.RED));
		});
		ctx.get().setPacketHandled(true);
	}
}
