package com.kamipath.mixin.client;

import java.util.List;

import com.dragonminez.client.gui.character.QuestTreeScreen;
import com.dragonminez.common.quest.Saga;
import com.kamipath.dmz.DmzStats;
import com.kamipath.hook.MixinHealth;
import com.kamipath.quest.KamiQuestSeeder;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The Kami Path is its own saga in the Quest Tree, and only Namekians see it. (The server refuses its
 * quests to other races anyway through their RACE prerequisite; this only keeps the tree tidy.)
 */
@Mixin(value = QuestTreeScreen.class, remap = false)
public abstract class QuestTreeScreenMixin {
	@Shadow(remap = false)
	@Final
	private List<Saga> availableSagas;

	@Shadow(remap = false)
	private int currentSagaIndex;

	@Inject(method = "loadAvailableSagas", at = @At("TAIL"), remap = false)
	private void kamipath$hideKamiPathFromOtherRaces(CallbackInfo ci) {
		MixinHealth.markApplied(MixinHealth.QUEST_TREE);
		if (availableSagas == null || DmzStats.isNamekian(Minecraft.getInstance().player)) return;
		if (availableSagas.removeIf(saga -> KamiQuestSeeder.SAGA_ID.equals(saga.getId()))) {
			currentSagaIndex = Math.max(0, Math.min(currentSagaIndex, availableSagas.size() - 1));
		}
	}
}
