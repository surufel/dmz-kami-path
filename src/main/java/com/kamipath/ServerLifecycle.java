package com.kamipath;

import java.nio.file.Path;

import com.dragonminez.common.dragonball.DragonBallDefinitions;
import com.dragonminez.common.dragonball.DragonDefinition;
import com.kamipath.config.KamiConfig;
import com.kamipath.hook.MixinHealth;
import com.kamipath.mixin.DragonBallsHandlerInvoker;
import com.kamipath.mixin.QuestEventsInvoker;
import com.kamipath.seat.KamiSeatService;
import com.kamipath.wish.KamiWishGate;
import com.kamipath.quest.KamiQuestSeeder;
import com.kamipath.wish.KamiWishLoader;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;

@Mod.EventBusSubscriber(modid = KamiPath.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ServerLifecycle {
	private ServerLifecycle() {
	}

	/** Runs before DMZ loads quests and wishes (it does that in ServerStartingEvent). */
	@SubscribeEvent
	public static void onAboutToStart(ServerAboutToStartEvent event) {
		KamiConfig.reload(FMLPaths.CONFIGDIR.get());
		Path worldRoot = event.getServer().getWorldPath(LevelResource.ROOT);
		int written = KamiQuestSeeder.seed(worldRoot);
		if (written > 0) KamiPath.LOGGER.info("Kami Path: seeded {} Kami Path saga file(s) into the world's dragonminez folder", written);
	}

	@SubscribeEvent
	public static void onStarted(ServerStartedEvent event) {
		KamiWishLoader.ensureLoaded(event.getServer());
		KamiSeatService.broadcastWorldState(event.getServer());
		probeHooks();
		MixinHealth.report();
	}

	/** Exercises each DMZ hook once so the startup report reflects what is really in place. */
	private static void probeHooks() {
		try {
			// With targetIndex 0 DMZ's loop body never runs, so the null arguments are never touched.
			QuestEventsInvoker.kamipath$isFirstUncompleted(null, null, null, 0);
			MixinHealth.markApplied(MixinHealth.QUEST_PROGRESS);
		} catch (Throwable t) {
			MixinHealth.markFailed(MixinHealth.QUEST_PROGRESS, t);
		}
		try {
			// DMZ's routine reads the level first, so a null level proves the hook is there without placing anything.
			DragonBallsHandlerInvoker.kamipath$generateBallSafely(null, null, 0, null);
			MixinHealth.markApplied(MixinHealth.BALL_PLACEMENT);
		} catch (NullPointerException expected) {
			MixinHealth.markApplied(MixinHealth.BALL_PLACEMENT);
		} catch (Throwable t) {
			MixinHealth.markFailed(MixinHealth.BALL_PLACEMENT, t);
		}
		try {
			DragonDefinition shenron = DragonBallDefinitions.getDragon(KamiWishGate.SHENRON);
			if (shenron != null) shenron.getWishCount();
		} catch (Throwable t) {
			MixinHealth.markFailed(MixinHealth.WISH_COUNT, t);
		}
		// The inert-balls rule is a plain Forge event, not a mixin: it is in place whenever the mod is loaded.
		MixinHealth.markApplied(MixinHealth.INERT_BALLS);
		// Server-side wish gating lives in KamiWish.grant, which always applies.
		MixinHealth.markApplied(MixinHealth.WISH_GATE);
	}
}
