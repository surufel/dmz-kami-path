package com.kamipath.network.s2c;

import java.util.function.Supplier;

import com.kamipath.client.ClientKiLocate;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

/** Points the Ki Locate HUD at a Dragon Ball until the given real-time instant. */
public record KiLocateS2C(BlockPos target, long expiresAtMs) {
	public static void encode(KiLocateS2C msg, FriendlyByteBuf buf) {
		buf.writeBlockPos(msg.target);
		buf.writeLong(msg.expiresAtMs);
	}

	public static KiLocateS2C decode(FriendlyByteBuf buf) {
		return new KiLocateS2C(buf.readBlockPos(), buf.readLong());
	}

	public static void handle(KiLocateS2C msg, Supplier<NetworkEvent.Context> ctx) {
		ctx.get().enqueueWork(() -> ClientKiLocate.set(msg.target.getX(), msg.target.getY(), msg.target.getZ(), msg.expiresAtMs));
		ctx.get().setPacketHandled(true);
	}
}
