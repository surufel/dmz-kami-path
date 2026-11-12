package com.kamipath.network.s2c;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import com.kamipath.client.ClientKamiWorld;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

/** Syncs world-level Kami state plus the server settings the client UI needs. */
public record KamiWorldStateS2C(boolean upgradeActive, int kamiWishCount, boolean ballsInert, int kamiStartIndex,
								int successionSeconds, List<String> clothingSets) {
	private static final int MAX_SETS = 256;

	public static void encode(KamiWorldStateS2C msg, FriendlyByteBuf buf) {
		buf.writeBoolean(msg.upgradeActive);
		buf.writeVarInt(msg.kamiWishCount);
		buf.writeBoolean(msg.ballsInert);
		buf.writeVarInt(msg.kamiStartIndex + 1);
		buf.writeVarInt(msg.successionSeconds);
		int count = Math.min(msg.clothingSets.size(), MAX_SETS);
		buf.writeVarInt(count);
		for (int i = 0; i < count; i++) buf.writeUtf(msg.clothingSets.get(i), 64);
	}

	public static KamiWorldStateS2C decode(FriendlyByteBuf buf) {
		boolean upgrade = buf.readBoolean();
		int wishCount = Math.max(0, Math.min(buf.readVarInt(), 3));
		boolean inert = buf.readBoolean();
		int start = buf.readVarInt() - 1;
		int seconds = buf.readVarInt();
		int count = Math.min(buf.readVarInt(), MAX_SETS);
		List<String> sets = new ArrayList<>();
		for (int i = 0; i < count; i++) sets.add(buf.readUtf(64));
		return new KamiWorldStateS2C(upgrade, wishCount, inert, start, seconds, sets);
	}

	public static void handle(KamiWorldStateS2C msg, Supplier<NetworkEvent.Context> ctx) {
		ctx.get().enqueueWork(() -> ClientKamiWorld.set(msg.upgradeActive, msg.kamiWishCount, msg.ballsInert, msg.kamiStartIndex,
				msg.successionSeconds, msg.clothingSets));
		ctx.get().setPacketHandled(true);
	}
}
