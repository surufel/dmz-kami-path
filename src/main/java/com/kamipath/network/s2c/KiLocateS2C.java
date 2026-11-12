package com.kamipath.network.s2c;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import com.kamipath.client.ClientKiLocate;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

/**
 * The Dragon Balls Ki Locate currently shows. {@code radar} draws all of them on the Kami radar;
 * otherwise the HUD points at the single ball sent. An expiry in the past switches the HUD off.
 */
public record KiLocateS2C(boolean radar, List<BlockPos> balls, long expiresAtMs, int radarRange) {
	private static final int MAX_BALLS = 64;

	public static KiLocateS2C off() {
		return new KiLocateS2C(false, List.of(), 0L, 0);
	}

	public static void encode(KiLocateS2C msg, FriendlyByteBuf buf) {
		buf.writeBoolean(msg.radar);
		int count = Math.min(msg.balls.size(), MAX_BALLS);
		buf.writeVarInt(count);
		for (int i = 0; i < count; i++) buf.writeBlockPos(msg.balls.get(i));
		buf.writeLong(msg.expiresAtMs);
		buf.writeVarInt(msg.radarRange);
	}

	public static KiLocateS2C decode(FriendlyByteBuf buf) {
		boolean radar = buf.readBoolean();
		int count = Math.min(buf.readVarInt(), MAX_BALLS);
		List<BlockPos> balls = new ArrayList<>(count);
		for (int i = 0; i < count; i++) balls.add(buf.readBlockPos());
		return new KiLocateS2C(radar, balls, buf.readLong(), buf.readVarInt());
	}

	public static void handle(KiLocateS2C msg, Supplier<NetworkEvent.Context> ctx) {
		ctx.get().enqueueWork(() -> {
			List<int[]> balls = new ArrayList<>(msg.balls.size());
			for (BlockPos pos : msg.balls) balls.add(new int[]{pos.getX(), pos.getY(), pos.getZ()});
			ClientKiLocate.set(msg.radar, balls, msg.expiresAtMs, msg.radarRange);
		});
		ctx.get().setPacketHandled(true);
	}
}
