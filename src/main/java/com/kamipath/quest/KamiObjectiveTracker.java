package com.kamipath.quest;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.dragonminez.common.quest.PlayerQuestData;
import com.dragonminez.common.quest.Quest;
import com.dragonminez.common.quest.QuestObjective;
import com.dragonminez.common.quest.QuestRegistry;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.server.storage.StorageManager;
import com.dragonminez.server.world.structure.helper.DMZStructures;
import com.kamipath.KamiPath;
import com.kamipath.dmz.DmzStats;
import com.kamipath.hook.MixinHealth;
import com.kamipath.mixin.QuestEventsInvoker;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Drives progress for MEDITATE and SENSE_KI objectives, once per second per player. */
@Mod.EventBusSubscriber(modid = KamiPath.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class KamiObjectiveTracker {
	private static final int BLINDNESS_TICKS = 140;
	private static final int BLINDNESS_REFRESH_SECONDS = 5;

	private static final Map<UUID, Vec3> MEDITATION_ANCHOR = new ConcurrentHashMap<>();
	private static final Set<UUID> DAMAGED = ConcurrentHashMap.newKeySet();
	private static final Set<UUID> SENSING = ConcurrentHashMap.newKeySet();

	private KamiObjectiveTracker() {
	}

	@SubscribeEvent
	public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
		if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
		if (player.tickCount % 20 != 0 || !MixinHealth.isEnabled(MixinHealth.QUEST_PROGRESS)) return;
		if (StorageManager.isLoadPending(player)) return;
		try {
			tick(player);
		} catch (Throwable t) {
			MixinHealth.markFailed(MixinHealth.QUEST_PROGRESS, t);
		}
	}

	private static void tick(ServerPlayer player) {
		StatsData data = DmzStats.get(player).orElse(null);
		if (data == null) return;
		PlayerQuestData pqd = data.getPlayerQuestData();
		if (pqd == null) return;
		boolean tookDamage = DAMAGED.remove(player.getUUID());
		boolean meditating = false;
		boolean sensing = false;

		for (String questKey : pqd.getAcceptedQuestIds()) {
			Quest quest = QuestRegistry.getQuest(questKey);
			if (quest == null || pqd.isQuestCompleted(questKey)) continue;
			for (int i = 0; i < quest.getObjectives().size(); i++) {
				QuestObjective objective = quest.getObjectives().get(i);
				if (!(objective instanceof MeditateObjective) && !(objective instanceof SenseKiObjective)) continue;
				int progress = pqd.getObjectiveProgress(questKey, i);
				if (progress >= quest.getObjectiveRequired(pqd, questKey, i)) continue;
				if (!quest.isParallelObjectives() && !QuestEventsInvoker.kamipath$isFirstUncompleted(pqd, questKey, quest, i)) continue;

				if (objective instanceof MeditateObjective) {
					meditating = true;
					Vec3 anchor = MEDITATION_ANCHOR.computeIfAbsent(player.getUUID(), id -> player.position());
					double moved = anchor.distanceTo(player.position());
					int next = MeditateRules.nextProgress(progress, player.isCrouching(), moved, tookDamage, inLookout(player));
					if (moved > 1.0) MEDITATION_ANCHOR.put(player.getUUID(), player.position());
					if (next != progress) {
						QuestEventsInvoker.kamipath$updateProgress(player, pqd, questKey, quest, i, next);
						QuestEventsInvoker.kamipath$checkAndComplete(player, pqd, questKey, quest);
					}
				} else {
					sensing = true;
					if (player.level().dimension() == Level.OVERWORLD
							&& (player.tickCount / 20) % BLINDNESS_REFRESH_SECONDS == 0) {
						player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, BLINDNESS_TICKS, 0, true, false, true));
					}
				}
			}
		}

		if (!meditating) MEDITATION_ANCHOR.remove(player.getUUID());
		if (sensing) {
			SENSING.add(player.getUUID());
		} else if (SENSING.remove(player.getUUID())) {
			player.removeEffect(MobEffects.BLINDNESS);
		}
		MixinHealth.markApplied(MixinHealth.QUEST_PROGRESS);
	}

	private static boolean inLookout(ServerPlayer player) {
		ServerLevel level = player.serverLevel();
		return level.structureManager().getStructureWithPieceAt(player.blockPosition(), DMZStructures.KAMILOOKOUT).isValid();
	}

	@SubscribeEvent
	public static void onDamage(LivingDamageEvent event) {
		if (event.getEntity() instanceof ServerPlayer player && MEDITATION_ANCHOR.containsKey(player.getUUID())) {
			DAMAGED.add(player.getUUID());
		}
	}

	@SubscribeEvent
	public static void onKill(LivingDeathEvent event) {
		if (!(event.getSource().getEntity() instanceof ServerPlayer player)) return;
		if (!(event.getEntity() instanceof Enemy) || !SENSING.contains(player.getUUID())) return;
		if (!player.hasEffect(MobEffects.BLINDNESS) || player.level().dimension() != Level.OVERWORLD) return;
		if (!MixinHealth.isEnabled(MixinHealth.QUEST_PROGRESS)) return;
		try {
			creditSenseKill(player);
		} catch (Throwable t) {
			MixinHealth.markFailed(MixinHealth.QUEST_PROGRESS, t);
		}
	}

	private static void creditSenseKill(ServerPlayer player) {
		StatsData data = DmzStats.get(player).orElse(null);
		if (data == null || data.getPlayerQuestData() == null) return;
		PlayerQuestData pqd = data.getPlayerQuestData();
		for (String questKey : pqd.getAcceptedQuestIds()) {
			Quest quest = QuestRegistry.getQuest(questKey);
			if (quest == null || pqd.isQuestCompleted(questKey)) continue;
			for (int i = 0; i < quest.getObjectives().size(); i++) {
				if (!(quest.getObjectives().get(i) instanceof SenseKiObjective)) continue;
				int progress = pqd.getObjectiveProgress(questKey, i);
				if (progress >= quest.getObjectiveRequired(pqd, questKey, i)) continue;
				if (!quest.isParallelObjectives() && !QuestEventsInvoker.kamipath$isFirstUncompleted(pqd, questKey, quest, i)) continue;
				QuestEventsInvoker.kamipath$updateProgress(player, pqd, questKey, quest, i, progress + 1);
				QuestEventsInvoker.kamipath$checkAndComplete(player, pqd, questKey, quest);
				return;
			}
		}
	}

	@SubscribeEvent
	public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
		UUID id = event.getEntity().getUUID();
		MEDITATION_ANCHOR.remove(id);
		DAMAGED.remove(id);
		SENSING.remove(id);
	}
}
