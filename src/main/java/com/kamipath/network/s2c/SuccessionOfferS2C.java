package com.kamipath.network.s2c;

import java.util.function.Supplier;

import com.kamipath.client.ClientSuccession;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

/** Tells the target that a Kami offered them the title; the Kami menu shows an accept button. */
public record SuccessionOfferS2C(String kamiName) {
	public static void encode(SuccessionOfferS2C msg, FriendlyByteBuf buf) {
		buf.writeUtf(msg.kamiName, 64);
	}

	public static SuccessionOfferS2C decode(FriendlyByteBuf buf) {
		return new SuccessionOfferS2C(buf.readUtf(64));
	}

	public static void handle(SuccessionOfferS2C msg, Supplier<NetworkEvent.Context> ctx) {
		ctx.get().enqueueWork(() -> ClientSuccession.offered(msg.kamiName, System.currentTimeMillis()));
		ctx.get().setPacketHandled(true);
	}
}
