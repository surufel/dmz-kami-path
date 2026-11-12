package com.kamipath.quest;

import com.dragonminez.common.quest.QuestObjectiveRegistry;
import com.dragonminez.common.quest.QuestRewardRegistry;
import net.minecraft.network.chat.Component;

/** Registers the addon's quest objective and reward types with DragonMineZ. */
public final class KamiQuestTypes {
	private KamiQuestTypes() {
	}

	public static void register() {
		QuestObjectiveRegistry.register(MeditateObjective.TYPE,
				json -> new MeditateObjective(json.has("seconds") ? json.get("seconds").getAsInt() : 60),
				(objective, out) -> out.addProperty("seconds", ((MeditateObjective) objective).getSeconds()),
				objective -> Component.translatable("quest.kamipath.meditate", ((MeditateObjective) objective).getSeconds()));

		QuestObjectiveRegistry.register(SenseKiObjective.TYPE,
				json -> new SenseKiObjective(json.has("count") ? json.get("count").getAsInt() : 1),
				(objective, out) -> out.addProperty("count", ((SenseKiObjective) objective).getCount()),
				objective -> Component.translatable("quest.kamipath.sense_ki", ((SenseKiObjective) objective).getCount()));

		QuestRewardRegistry.register(KamiStageReward.TYPE,
				json -> new KamiStageReward(json.has("rank") ? json.get("rank").getAsInt() : 0),
				(reward, out) -> out.addProperty("rank", ((KamiStageReward) reward).getRank()));

		QuestRewardRegistry.register(KamiWishUnlockReward.TYPE,
				json -> new KamiWishUnlockReward(json.has("key") ? json.get("key").getAsString() : ""),
				(reward, out) -> out.addProperty("key", ((KamiWishUnlockReward) reward).getKey()));
	}
}
