package com.kamipath.config;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * Writes the server config as JSON with a {@code //} comment above every option: what it does and its
 * default in parentheses. The file is still read by the same JSON reader, which skips the comments.
 * Pure text building, no Minecraft classes.
 */
public final class KamiConfigComments {
	private static final Gson PRETTY = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
	private static final Gson COMPACT = new GsonBuilder().disableHtmlEscaping().create();

	/** Section titles, keyed by the first option of the section. */
	private static final Map<String, String> SECTIONS = new LinkedHashMap<>();
	/** What each option does, keyed by its path ("kiLocate.radarRange"); "*.x" covers x in every power. */
	private static final Map<String, List<String>> NOTES = new LinkedHashMap<>();

	static {
		SECTIONS.put("seatMode", "THE SEAT - who can be Kami, and what happens around the title");
		SECTIONS.put("kiLocate", "POWERS - cooldowns, reach and cost of what the Kami menu can do");
		SECTIONS.put("weightRankShares", "CREATION - limits on the weights and clothing a Kami can make");
		SECTIONS.put("restoreEarthRadius", "WISHES - tuning of the Kami wishes (the wish list itself is in kamipath-wishes.json)");

		note("seatMode", "How many Kamis the world can have. \"UNIQUE\": one Guardian at a time, the title is passed on.",
				"\"UNLIMITED\": every Namekian who finishes the path becomes Kami.");
		note("alignmentGraceDays", "Minecraft days a Kami whose alignment is no longer GOOD keeps the title (powers sealed)",
				"before losing it. 0 removes the title at once.");
		note("inertBallsWhenKamiDead", "true: while the Kami is dead, Earth's Dragon Balls cannot summon Shenron.",
				"false: the balls keep working; only the Kami wishes are missing.");
		note("successionAcceptSeconds", "Seconds a player has to accept the title when the Kami offers it to them.");
		note("showRankInNames", "true: \"Name, Kami-sama\" style titles in chat, above heads and in the player list.",
				"false: the normal Minecraft names.");

		note("kiLocate", "Ki Locate: finds Earth's Dragon Balls. The Kami switches a radar on and off; lower ranks get a timed pointer.");
		note("kiLocate.kamiCooldownEnabled", "true: the Kami must wait kamiCooldownSeconds before switching the radar on again.");
		note("kiLocate.kamiCooldownSeconds", "That wait, in seconds. Only used when kamiCooldownEnabled is true.");
		note("kiLocate.radarRange", "Blocks from the centre of the Kami's radar to its edge.");
		note("kiLocate.ranks", "For ranks below Kami (2 Apprentice, 3 Disciple, 4 Candidate): how long the pointer lasts",
				"(durationSeconds) and the wait before the next use (cooldownSeconds). A rank left out cannot use Ki Locate.");
		note("healOthers", "Heal Others: restores the selected player, or everyone close by.");
		note("createWeights", "Create Weights: makes training weights for the Kami or the selected player.");
		note("createClothing", "Create Clothing: makes a DragonMineZ outfit for the Kami or the selected player.");
		note("kamiBless", "Kami's Blessing: a temporary blessing for the players around the Kami.");
		note("reunite", "Reunite Dragon Balls: calls all of Earth's Dragon Balls to the Kami. 3600 seconds = 3 Minecraft days.");
		note("*.cooldownSeconds", "Seconds before the power can be used again. 0 = no wait.");
		note("*.range", "How far away the selected player may be, in blocks. 0 = not used by this power.");
		note("*.kiCostPercent", "Share of the user's maximum ki the power costs, 0 to 100.");
		note("*.durationSeconds", "How long the effect lasts, in seconds. 0 = not used by this power.");
		note("*.areaRadius", "Radius in blocks when the power works on everyone nearby. 0 = not used by this power.");

		note("weightRankShares", "Share (0 to 1) of DragonMineZ's heaviest weight each rank may create: \"rank\": share.",
				"3 Disciple, 4 Candidate, 5 Kami. A rank left out cannot create weights.");
		note("clothingDenyList", "DragonMineZ outfits the Kami may NOT create, by set id (for example \"piccolo_armor\").",
				"Empty = every DragonMineZ outfit is allowed.");

		note("restoreEarthRadius", "Restore the Earth: blocks around the wisher in which destroyed ground is put back. 1 to 256.");
		note("harvestRadius", "Bless the Harvest: blocks around the wisher in which crops ripen. 1 to 256.");
		note("senzuWishCount", "Senzu Beans given by Shenron's own Senzu wish while a Kami who learned the Wishes of Fortune",
				"is alive. 0 = leave DragonMineZ's wish as it is.");
		note("divineBoonMinutes", "Divine Boon: minutes the training bonus lasts. 1 to 1440.");
		note("divineBoonTpMultiplier", "Divine Boon: training points are multiplied by this while it lasts. 1.0 to 100.0.");
	}

	private KamiConfigComments() {
	}

	private static void note(String path, String... lines) {
		NOTES.put(path, List.of(lines));
	}

	/** The whole file: a header, then every option with its comment. */
	public static String render(KamiServerConfig config) {
		JsonObject values = PRETTY.toJsonTree(config.populated()).getAsJsonObject();
		JsonObject defaults = PRETTY.toJsonTree(KamiServerConfig.defaults()).getAsJsonObject();
		StringBuilder out = new StringBuilder();
		out.append("// DMZ Addon: Kami Path - server settings.\n");
		out.append("// Lines starting with // are comments. Each option is explained above it, with its default in (parentheses).\n");
		out.append("// After editing, run /kamipath reload or restart the server. An option you delete goes back to its default.\n");
		out.append("// To get this file back with every default, delete it and restart.\n");
		out.append("{\n");
		int index = 0;
		for (Map.Entry<String, JsonElement> entry : values.entrySet()) {
			String key = entry.getKey();
			String section = SECTIONS.get(key);
			if (section != null) {
				out.append("\n  // ==================================================================\n");
				out.append("  // ").append(section).append('\n');
				out.append("  // ==================================================================\n");
			}
			out.append('\n');
			JsonElement fallback = defaults.get(key);
			describe(out, key, key, fallback, "  // ");
			if (fallback != null && fallback.isJsonObject()) {
				for (Map.Entry<String, JsonElement> sub : fallback.getAsJsonObject().entrySet()) {
					describe(out, key + "." + sub.getKey(), sub.getKey(), sub.getValue(), "  //   ");
				}
			}
			String value = PRETTY.toJson(entry.getValue()).replace("\n", "\n  ");
			out.append("  \"").append(key).append("\": ").append(value);
			out.append(++index < values.size() ? ",\n" : "\n");
		}
		out.append("}\n");
		return out.toString();
	}

	private static void describe(StringBuilder out, String path, String name, JsonElement fallback, String prefix) {
		List<String> lines = NOTES.get(path);
		if (lines == null && path.contains(".")) lines = NOTES.get("*." + name);
		if (lines == null) lines = List.of("");
		// A whole section's default is spelled out option by option below it; anything else shows it here.
		String suffix = fallback == null || fallback.isJsonObject() && hasNotedChildren(path, fallback.getAsJsonObject())
				? "" : " (default: " + COMPACT.toJson(fallback) + ")";
		for (int i = 0; i < lines.size(); i++) {
			out.append(prefix).append(i == 0 ? name + ": " : "  ").append(lines.get(i));
			if (i == lines.size() - 1) out.append(suffix);
			out.append('\n');
		}
	}

	private static boolean hasNotedChildren(String path, JsonObject object) {
		if (path.contains(".")) return false;
		for (String child : object.keySet()) {
			if (NOTES.containsKey(path + "." + child) || NOTES.containsKey("*." + child)) return true;
		}
		return false;
	}
}
