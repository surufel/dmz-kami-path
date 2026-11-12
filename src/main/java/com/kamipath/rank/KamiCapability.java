package com.kamipath.rank;

import java.util.Optional;

import com.kamipath.KamiPath;
import com.kamipath.network.KamiNetwork;
import com.kamipath.network.s2c.KamiPlayerSyncS2C;
import com.kamipath.power.CreateWeightsPower;
import com.kamipath.seat.KamiSeatService;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;

public final class KamiCapability {
	public static final Capability<KamiPlayerData> INSTANCE = CapabilityManager.get(new CapabilityToken<>() {
	});
	public static final ResourceLocation ID = KamiPath.id("kami_data");

	private KamiCapability() {
	}

	public static Optional<KamiPlayerData> get(Player player) {
		return player == null ? Optional.empty() : player.getCapability(INSTANCE).resolve();
	}

	public static int rank(Player player) {
		return get(player).map(KamiPlayerData::getRank).orElse(0);
	}

	public static void sync(ServerPlayer player) {
		get(player).ifPresent(data -> KamiNetwork.sendTo(player, new KamiPlayerSyncS2C(data.getRank(),
				KamiSeatService.isKami(player.server, player.getUUID()),
				KamiSeatService.isSuspended(player.server, player.getUUID()),
				CreateWeightsPower.maxWeightFor(data.getRank()), data.allReadyAt())));
		KamiTitles.refresh(player);
	}

	public static final class Provider implements ICapabilitySerializable<CompoundTag> {
		private final KamiPlayerData data = new KamiPlayerData();
		private final LazyOptional<KamiPlayerData> optional = LazyOptional.of(() -> data);

		@Override
		public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
			return cap == INSTANCE ? optional.cast() : LazyOptional.empty();
		}

		@Override
		public CompoundTag serializeNBT() {
			return data.save();
		}

		@Override
		public void deserializeNBT(CompoundTag tag) {
			data.load(tag);
		}
	}
}
