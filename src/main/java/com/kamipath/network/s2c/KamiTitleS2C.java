package com.kamipath.network.s2c;

import java.util.UUID;
import java.util.function.Supplier;

import com.kamipath.client.ClientHooks;
import com.kamipath.rank.KamiTitles;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

/** Tells clients which Kami Path title to show after a player's name (0 = none). */
public record KamiTitleS2C(UUID player, int titleRank) {
	public static void encode(KamiTitleS2C msg, FriendlyByteBuf buf) {
		buf.writeUUID(msg.player);
		buf.writeVarInt(msg.titleRank);
	}

	public static KamiTitleS2C decode(FriendlyByteBuf buf) {
		return new KamiTitleS2C(buf.readUUID(), buf.readVarInt());
	}

	public static void handle(KamiTitleS2C msg, Supplier<NetworkEvent.Context> ctx) {
		ctx.get().enqueueWork(() -> {
			KamiTitles.setClientTitle(msg.player, Math.max(0, Math.min(5, msg.titleRank)));
			DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.refreshDisplayName(msg.player));
		});
		ctx.get().setPacketHandled(true);
	}
}
