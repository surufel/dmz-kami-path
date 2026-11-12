package com.kamipath.seat;

import java.util.Set;

import com.kamipath.client.ClientKamiWorld;
import com.kamipath.config.KamiConfig;
import com.kamipath.wish.KamiWishGate;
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
	private static volatile Set<String> serverActiveUnlocks = Set.of();

	private KamiWorldFlags() {
	}

	public static void update(MinecraftServer server) {
		KamiSeatData data = KamiSeatData.get(server);
		var kamis = data.kamis();
		serverUpgradeActive = SeatRules.upgradeActive(kamis);
		serverBallsInert = SeatRules.ballsInert(kamis, KamiConfig.get().getInertBallsWhenKamiDead());
		serverActiveUnlocks = Set.copyOf(SeatRules.activeUnlocks(kamis, data.wishUnlocks()));
	}

	public static void reset() {
		serverUpgradeActive = false;
		serverBallsInert = false;
		serverActiveUnlocks = Set.of();
	}

	/** Whether a living, pure Kami holds the seat (the Kami wishes exist at all). */
	public static boolean upgradeActive() {
		return ServerLifecycleHooks.getCurrentServer() != null ? serverUpgradeActive : ClientKamiWorld.upgradeActive();
	}

	/** How many wishes such a Kami has taught Shenron to grant: 0 (Shenron's own count), 2 or 3. */
	public static int kamiWishCount() {
		return ServerLifecycleHooks.getCurrentServer() != null
				? KamiWishGate.kamiWishCount(serverActiveUnlocks) : ClientKamiWorld.kamiWishCount();
	}

	/** Server only: the wish unlocks currently in force. */
	public static Set<String> activeUnlocks() {
		return serverActiveUnlocks;
	}

	public static boolean ballsInert() {
		return ServerLifecycleHooks.getCurrentServer() != null ? serverBallsInert : ClientKamiWorld.ballsInert();
	}
}
