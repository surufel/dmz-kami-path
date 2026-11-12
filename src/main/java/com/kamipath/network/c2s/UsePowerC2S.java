package com.kamipath.network.c2s;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import com.dragonminez.common.network.PacketRateLimiter;
import com.kamipath.config.KamiConfig;
import com.kamipath.config.KamiServerConfig;
import com.kamipath.dmz.DmzStats;
import com.kamipath.power.KamiPower;
import com.kamipath.power.PowerContext;
import com.kamipath.power.PowerRegistry;
import com.kamipath.power.PowerValidator;
import com.kamipath.rank.CooldownRules;
import com.kamipath.rank.KamiCapability;
import com.kamipath.rank.KamiPlayerData;
import com.kamipath.seat.KamiSeatService;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/** A request to use a Kami power. Nothing in it is trusted: every gate is re-checked on the server. */
public record UsePowerC2S(String powerId, Optional<UUID> target, String arg, int value) {
	private static final int MAX_ID = 32;
	private static final int MAX_ARG = 64;
	private static final long MIN_INTERVAL_TICKS = 5;

	public static void encode(UsePowerC2S msg, FriendlyByteBuf buf) {
		buf.writeUtf(msg.powerId, MAX_ID);
		buf.writeOptional(msg.target, FriendlyByteBuf::writeUUID);
		buf.writeUtf(msg.arg, MAX_ARG);
		buf.writeInt(msg.value);
	}

	public static UsePowerC2S decode(FriendlyByteBuf buf) {
		return new UsePowerC2S(buf.readUtf(MAX_ID), buf.readOptional(FriendlyByteBuf::readUUID), buf.readUtf(MAX_ARG), buf.readInt());
	}

	public static void handle(UsePowerC2S msg, Supplier<NetworkEvent.Context> ctx) {
		ctx.get().enqueueWork(() -> {
			ServerPlayer player = ctx.get().getSender();
			if (player != null) msg.run(player);
		});
		ctx.get().setPacketHandled(true);
	}

	private void run(ServerPlayer player) {
		if (!PacketRateLimiter.allow(player.getUUID(), "kamipath_power", player.server.getTickCount(), MIN_INTERVAL_TICKS)) return;
		KamiPower power = PowerRegistry.get(powerId);
		KamiPlayerData data = KamiCapability.get(player).orElse(null);
		if (power == null || data == null) return;
		if (power.switchOff(player)) {
			KamiCapability.sync(player);
			return;
		}

		KamiServerConfig.PowerConfig config = power.config(KamiConfig.get());
		long now = System.currentTimeMillis();
		boolean impure = !DmzStats.isGood(player) || KamiSeatService.isSuspended(player.server, player.getUUID());
		Optional<String> refusal = PowerValidator.check(data.getRank(), KamiSeatService.isKami(player.server, player.getUUID()),
				DmzStats.isAlive(player), impure, data.getReadyAt(power.id()), now, power.minRank(), power.requiresTitle());
		if (refusal.isPresent()) {
			if (refusal.get().equals("power.kamipath.cooldown")) {
				fail(player, Component.translatable(refusal.get(), CooldownRules.remainingSeconds(data.getReadyAt(power.id()), now)));
			} else {
				fail(player, Component.translatable(refusal.get()));
			}
			return;
		}

		ServerPlayer targetPlayer = null;
		if (target.isPresent() && !target.get().equals(player.getUUID())) {
			targetPlayer = player.server.getPlayerList().getPlayer(target.get());
			double range = config.getRange();
			if (targetPlayer == null || targetPlayer.level() != player.level()
					|| (range > 0 && targetPlayer.distanceTo(player) > range) || !player.hasLineOfSight(targetPlayer)) {
				fail(player, Component.translatable("power.kamipath.no_target"));
				return;
			}
		}

		Component failure = power.use(player, new PowerContext(targetPlayer, arg, value));
		if (failure != null) {
			fail(player, failure);
			return;
		}
		data.setReadyAt(power.id(), CooldownRules.readyAt(now, power.cooldownSeconds(player, KamiConfig.get())));
		KamiCapability.sync(player);
		player.displayClientMessage(Component.translatable("power.kamipath.used",
				Component.translatable("power.kamipath." + power.id())).withStyle(ChatFormatting.GREEN), true);
	}

	private static void fail(ServerPlayer player, Component reason) {
		player.displayClientMessage(reason.copy().withStyle(ChatFormatting.RED), true);
	}
}
