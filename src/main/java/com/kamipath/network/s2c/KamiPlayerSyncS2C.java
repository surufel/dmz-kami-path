package com.kamipath.network.s2c;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

import com.kamipath.client.ClientKamiState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

/** Syncs the owning player's rank, title, cooldowns and weight limit. */
public record KamiPlayerSyncS2C(int rank, boolean isKami, boolean suspended, int maxWeight, Map<String, Long> readyAt) {
	private static final int MAX_ENTRIES = 32;

	public static void encode(KamiPlayerSyncS2C msg, FriendlyByteBuf buf) {
		buf.writeVarInt(msg.rank);
		buf.writeBoolean(msg.isKami);
		buf.writeBoolean(msg.suspended);
		buf.writeVarInt(msg.maxWeight);
		buf.writeVarInt(Math.min(msg.readyAt.size(), MAX_ENTRIES));
		int written = 0;
		for (Map.Entry<String, Long> entry : msg.readyAt.entrySet()) {
			if (written++ >= MAX_ENTRIES) break;
			buf.writeUtf(entry.getKey(), 64);
			buf.writeLong(entry.getValue());
		}
	}

	public static KamiPlayerSyncS2C decode(FriendlyByteBuf buf) {
		int rank = buf.readVarInt();
		boolean isKami = buf.readBoolean();
		boolean suspended = buf.readBoolean();
		int maxWeight = buf.readVarInt();
		int size = Math.min(buf.readVarInt(), MAX_ENTRIES);
		Map<String, Long> readyAt = new HashMap<>();
		for (int i = 0; i < size; i++) readyAt.put(buf.readUtf(64), buf.readLong());
		return new KamiPlayerSyncS2C(rank, isKami, suspended, maxWeight, readyAt);
	}

	public static void handle(KamiPlayerSyncS2C msg, Supplier<NetworkEvent.Context> ctx) {
		ctx.get().enqueueWork(() -> ClientKamiState.set(msg.rank, msg.isKami, msg.suspended, msg.maxWeight, msg.readyAt));
		ctx.get().setPacketHandled(true);
	}
}
