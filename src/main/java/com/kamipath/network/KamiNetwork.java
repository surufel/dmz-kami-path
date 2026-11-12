package com.kamipath.network;

import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;

import com.kamipath.KamiPath;
import com.kamipath.network.c2s.SuccessionC2S;
import com.kamipath.network.c2s.UsePowerC2S;
import com.kamipath.network.c2s.WishChoiceC2S;
import com.kamipath.network.s2c.KamiPlayerSyncS2C;
import com.kamipath.network.s2c.KamiTitleS2C;
import com.kamipath.network.s2c.KamiWorldStateS2C;
import com.kamipath.network.s2c.KiLocateS2C;
import com.kamipath.network.s2c.OpenChoiceS2C;
import com.kamipath.network.s2c.SuccessionOfferS2C;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class KamiNetwork {
	private static final String PROTOCOL = "1";
	public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
			KamiPath.id("main"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);
	private static int nextId;

	private KamiNetwork() {
	}

	/** Packet ids are sequential: APPEND new registrations at the end, never reorder or insert. */
	public static void register() {
		s2c(KamiPlayerSyncS2C.class, KamiPlayerSyncS2C::encode, KamiPlayerSyncS2C::decode, KamiPlayerSyncS2C::handle);
		s2c(KamiWorldStateS2C.class, KamiWorldStateS2C::encode, KamiWorldStateS2C::decode, KamiWorldStateS2C::handle);
		c2s(UsePowerC2S.class, UsePowerC2S::encode, UsePowerC2S::decode, UsePowerC2S::handle);
		s2c(KiLocateS2C.class, KiLocateS2C::encode, KiLocateS2C::decode, KiLocateS2C::handle);
		c2s(SuccessionC2S.class, SuccessionC2S::encode, SuccessionC2S::decode, SuccessionC2S::handle);
		s2c(SuccessionOfferS2C.class, SuccessionOfferS2C::encode, SuccessionOfferS2C::decode, SuccessionOfferS2C::handle);
		s2c(OpenChoiceS2C.class, OpenChoiceS2C::encode, OpenChoiceS2C::decode, OpenChoiceS2C::handle);
		c2s(WishChoiceC2S.class, WishChoiceC2S::encode, WishChoiceC2S::decode, WishChoiceC2S::handle);
		s2c(KamiTitleS2C.class, KamiTitleS2C::encode, KamiTitleS2C::decode, KamiTitleS2C::handle);
	}

	private static <T> void s2c(Class<T> type, BiConsumer<T, FriendlyByteBuf> encode, Function<FriendlyByteBuf, T> decode,
								BiConsumer<T, Supplier<NetworkEvent.Context>> handle) {
		CHANNEL.registerMessage(nextId++, type, encode, decode, handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
	}

	private static <T> void c2s(Class<T> type, BiConsumer<T, FriendlyByteBuf> encode, Function<FriendlyByteBuf, T> decode,
								BiConsumer<T, Supplier<NetworkEvent.Context>> handle) {
		CHANNEL.registerMessage(nextId++, type, encode, decode, handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
	}

	public static void sendTo(ServerPlayer player, Object message) {
		CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), message);
	}

	public static void sendAll(Object message) {
		CHANNEL.send(PacketDistributor.ALL.noArg(), message);
	}

	public static void sendToServer(Object message) {
		CHANNEL.sendToServer(message);
	}
}
