package com.kamipath.seat;

import com.kamipath.client.ClientKamiWorld;
import com.kamipath.config.KamiConfig;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.server.ServerLifecycleHooks;

/**
 * Cheap, side-agnostic view of the world Kami state for code that runs on both sides (mixins).
 * When a server is running in this JVM (dedicated or integrated) its state is authoritative;
 * otherwise the synced client copy is used.
 */
public final class KamiWorldFlags {
	private static volatile boolean serverUpgradeActive;
	private static volatile boolean serverBallsInert;

	private KamiWorldFlags() {
	}

	public static void update(MinecraftServer server) {
		var kamis = KamiSeatData.get(server).kamis();
		serverUpgradeActive = SeatRules.upgradeActive(kamis);
		serverBallsInert = SeatRules.ballsInert(kamis, KamiConfig.get().getInertBallsWhenKamiDead());
	}

	public static void reset() {
		serverUpgradeActive = false;
		serverBallsInert = false;
	}

	public static boolean upgradeActive() {
		return ServerLifecycleHooks.getCurrentServer() != null ? serverUpgradeActive : ClientKamiWorld.upgradeActive();
	}

	public static boolean ballsInert() {
		return ServerLifecycleHooks.getCurrentServer() != null ? serverBallsInert : ClientKamiWorld.ballsInert();
	}
}
