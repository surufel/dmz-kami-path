package com.kamipath.wish.types;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.dragonminez.common.config.ConfigManager;
import com.dragonminez.common.config.SkillsConfig;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.skills.Skill;
import com.kamipath.dmz.DmzStats;
import com.kamipath.wish.KamiWish;
import com.kamipath.wish.RefundRules;
import com.kamipath.wish.WishChoices;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Lets the wisher take one level off a learned skill and get that level's TP cost back. */
public final class RestoreTechniqueWish extends KamiWish {
	public static final String TYPE = "kamipath:restore_technique";
	public static final String KIND = "technique";

	public RestoreTechniqueWish(String name, String description) {
		super(name, description, TYPE);
	}

	@Override
	protected void grantKami(ServerPlayer player) {
		StatsData data = DmzStats.get(player).orElse(null);
		if (data == null) return;
		List<String> ids = new ArrayList<>();
		List<Component> labels = new ArrayList<>();
		for (Map.Entry<String, Skill> entry : new TreeMap<>(data.getBaseSkills().getAllSkills()).entrySet()) {
			int level = entry.getValue().getLevel();
			int refund = refund(entry.getKey(), level);
			if (refund <= 0 || entry.getKey().length() > 64) continue;
			ids.add(entry.getKey());
			labels.add(Component.translatable("wish.kamipath.restore_technique.option", entry.getKey(), level, refund));
		}
		if (ids.isEmpty()) {
			player.sendSystemMessage(Component.translatable("wish.kamipath.restore_technique.none").withStyle(ChatFormatting.YELLOW));
			return;
		}
		WishChoices.open(player, KIND, ids, labels);
	}

	private static int refund(String skill, int level) {
		SkillsConfig.SkillCosts costs = ConfigManager.getSkillsConfig().getSkillCosts(skill);
		return costs == null ? 0 : RefundRules.refundFor(costs.getCosts(), level);
	}

	public static Component onChoice(ServerPlayer player, String skill) {
		StatsData data = DmzStats.get(player).orElse(null);
		if (data == null || !data.getBaseSkills().hasSkill(skill)) return Component.translatable("wish.kamipath.choice_invalid");
		int level = data.getBaseSkills().getSkillLevel(skill);
		int refund = refund(skill, level);
		if (refund <= 0) return Component.translatable("wish.kamipath.choice_invalid");
		data.getBaseSkills().setSkillLevel(skill, level - 1);
		data.getResources().addTrainingPoints(refund, false);
		DmzStats.sync(player);
		player.sendSystemMessage(Component.translatable("wish.kamipath.restore_technique.done", skill, level - 1, refund)
				.withStyle(ChatFormatting.GOLD));
		return null;
	}
}
