package com.kamipath.wish.types;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.dragonminez.common.config.ConfigManager;
import com.dragonminez.common.network.NetworkHandler;
import com.dragonminez.common.network.S2C.StatsSyncS2C;
import com.dragonminez.common.racial.RacialReset;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.character.AppearanceValidator;
import com.dragonminez.common.stats.character.Character;
import com.dragonminez.common.util.TransformationsHelper;
import com.dragonminez.common.wish.wishes.ReCustomizeWish;
import com.kamipath.dmz.DmzStats;
import com.kamipath.seat.KamiSeatService;
import com.kamipath.wish.KamiWish;
import com.kamipath.wish.WishChoices;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Changes the wisher's race. Level, stats and TPs are kept (the new race's multipliers apply); racial
 * forms, the racial skill and tail state are reset. A Kami who stops being Namekian loses the title.
 */
public final class RaceChangeWish extends KamiWish {
	public static final String TYPE = "kamipath:race_change";
	public static final String KIND = "race";

	public RaceChangeWish(String name, String description) {
		super(name, description, TYPE);
	}

	@Override
	protected void grantKami(ServerPlayer player) {
		String current = DmzStats.race(player).toLowerCase(Locale.ROOT);
		boolean kami = KamiSeatService.isKami(player.server, player.getUUID());
		List<String> ids = new ArrayList<>();
		List<Component> labels = new ArrayList<>();
		for (String race : ConfigManager.getLoadedRaces()) {
			String id = race.toLowerCase(Locale.ROOT);
			if (id.equals(current) || id.length() > 64) continue;
			ids.add(id);
			Component name = Component.literal(java.lang.Character.toUpperCase(id.charAt(0)) + id.substring(1));
			labels.add(kami && !id.equals(DmzStats.NAMEKIAN)
					? Component.translatable("gui.kamipath.race.kami_warning", name).withStyle(ChatFormatting.RED)
					: name);
		}
		if (ids.isEmpty()) return;
		WishChoices.open(player, KIND, ids, labels);
	}

	public static Component onChoice(ServerPlayer player, String choice) {
		String race = choice.toLowerCase(Locale.ROOT);
		StatsData data = DmzStats.get(player).orElse(null);
		if (data == null || !ConfigManager.isRaceLoaded(race) || race.equalsIgnoreCase(data.getCharacter().getRaceName())) {
			return Component.translatable("wish.kamipath.choice_invalid");
		}

		Character character = data.getCharacter();
		character.clearActiveForm(player);
		character.clearActiveStackForm(player);
		RacialReset.reset(player, data);
		character.setRace(race);
		character.setCharacterClass(AppearanceValidator.characterClass(race, character.getCharacterClass(), character.getCharacterClass()));
		Boolean tail = ConfigManager.getRaceCharacter(race).getHasSaiyanTail();
		character.setHasSaiyanTail(tail != null && tail);
		character.setSelectedFormGroup(TransformationsHelper.getGroupWithFirstAvailableForm(data));
		character.setSelectedForm(TransformationsHelper.getFirstAvailableForm(data));
		character.setSelectedStackFormGroup(TransformationsHelper.getGroupWithFirstAvailableStackForm(data));
		character.setSelectedStackForm(TransformationsHelper.getFirstAvailableStackForm(data));
		player.refreshDimensions();
		NetworkHandler.sendToTrackingEntityAndSelf(new StatsSyncS2C(player), player);

		if (!race.equals(DmzStats.NAMEKIAN) && KamiSeatService.isKami(player.server, player.getUUID())) {
			KamiSeatService.strip(player.server, player.getUUID(), "message.kamipath.stripped.race");
		}
		player.sendSystemMessage(Component.translatable("wish.kamipath.race_change.done", race).withStyle(ChatFormatting.GOLD));
		// Hand over to DMZ's own re-customize flow so the player can fix their look for the new race.
		new ReCustomizeWish("wish.kamipath.race_change.name", "wish.kamipath.race_change.desc").grant(player);
		return null;
	}
}
