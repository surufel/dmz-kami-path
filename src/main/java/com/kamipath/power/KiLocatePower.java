package com.kamipath.power;

import java.util.List;
import java.util.Optional;

import com.dragonminez.server.world.data.DragonBallSavedData;
import com.kamipath.config.KamiConfig;
import com.kamipath.config.KamiServerConfig;
import com.kamipath.network.KamiNetwork;
import com.kamipath.network.s2c.KiLocateS2C;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

/** Senses the nearest Earth Dragon Ball without a radar and points the HUD at it for a while. */
public final class KiLocatePower implements KamiPower {
	public static final String ID = "ki_locate";
	public static final String EARTH_SET = "earth";

	@Override
	public String id() {
		return ID;
	}

	@Override
	public int minRank() {
		return 2;
	}

	@Override
	public boolean requiresTitle() {
		return false;
	}

	@Override
	public KamiServerConfig.PowerConfig config(KamiServerConfig config) {
		return config.getKiLocate();
	}

	@Override
	public Component use(ServerPlayer user, PowerContext ctx) {
		if (user.level().dimension() != Level.OVERWORLD) {
			return Component.translatable("power.kamipath.wrong_dimension");
		}
		List<LocateRules.Pos> known = DragonBallSavedData.get(user.server.overworld())
				.getAllKnownPositionsForRadar(EARTH_SET).stream()
				.map(p -> new LocateRules.Pos(p.getX(), p.getY(), p.getZ())).toList();
		BlockPos here = user.blockPosition();
		Optional<LocateRules.Pos> nearest = LocateRules.nearest(new LocateRules.Pos(here.getX(), here.getY(), here.getZ()), known);
		if (nearest.isEmpty()) return Component.translatable("power.kamipath.no_balls");
		LocateRules.Pos pos = nearest.get();
		long expiresAt = System.currentTimeMillis() + config(KamiConfig.get()).getDurationSeconds() * 1000L;
		KamiNetwork.sendTo(user, new KiLocateS2C(new BlockPos(pos.x(), pos.y(), pos.z()), expiresAt));
		return null;
	}
}
