package com.kamipath.mixin;

import com.dragonminez.common.quest.PlayerQuestData;
import com.dragonminez.common.quest.Quest;
import com.dragonminez.server.events.QuestEvents;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Exposes DMZ's package-private quest progress helpers so addon objectives fire the same events as built-ins. */
@Mixin(value = QuestEvents.class, remap = false)
public interface QuestEventsInvoker {
	@Invoker(value = "updateProgress", remap = false)
	static void kamipath$updateProgress(ServerPlayer player, PlayerQuestData pqd, String questKey, Quest quest,
										int objectiveIndex, int newProgress) {
		throw new AssertionError("mixin not applied");
	}

	@Invoker(value = "checkAndComplete", remap = false)
	static void kamipath$checkAndComplete(ServerPlayer player, PlayerQuestData pqd, String questKey, Quest quest) {
		throw new AssertionError("mixin not applied");
	}

	@Invoker(value = "isFirstUncompleted", remap = false)
	static boolean kamipath$isFirstUncompleted(PlayerQuestData pqd, String questKey, Quest quest, int targetIndex) {
		throw new AssertionError("mixin not applied");
	}
}
