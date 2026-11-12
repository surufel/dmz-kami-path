package com.kamipath.config;

import net.minecraftforge.common.ForgeConfigSpec;

/** Per-player client settings. */
public final class KamiClientConfig {
	public static final ForgeConfigSpec SPEC;
	public static final ForgeConfigSpec.IntValue HUD_X;
	public static final ForgeConfigSpec.IntValue HUD_Y;
	public static final ForgeConfigSpec.IntValue RADAR_MARGIN_X;
	public static final ForgeConfigSpec.IntValue RADAR_MARGIN_Y;
	public static final ForgeConfigSpec.BooleanValue EMPTY_HAND_OPENS_MENU;
	public static final ForgeConfigSpec.BooleanValue SHOW_TITLES;

	static {
		ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
		builder.push("kiLocateHud");
		HUD_X = builder.comment("Horizontal offset of the Ki Locate compass from the screen centre, in pixels.")
				.defineInRange("hudX", 0, -2000, 2000);
		HUD_Y = builder.comment("Distance of the Ki Locate compass from the top of the screen, in pixels.")
				.defineInRange("hudY", 28, 0, 2000);
		RADAR_MARGIN_X = builder.comment("Distance of the Kami radar from the right edge of the screen, in pixels.")
				.defineInRange("radarMarginX", 6, 0, 2000);
		RADAR_MARGIN_Y = builder.comment("Distance of the Kami radar from the top of the screen, in pixels.")
				.defineInRange("radarMarginY", 6, 0, 2000);
		builder.pop();
		builder.push("menu");
		EMPTY_HAND_OPENS_MENU = builder.comment("Open the Kami menu when right-clicking the air with an empty hand.",
						"Right-clicking a player with an empty hand, the Kami Staff and the keybind always open it.")
				.define("emptyHandOpensMenu", false);
		builder.pop();
		builder.push("names");
		SHOW_TITLES = builder.comment("Show Kami Path titles (\"Name, Kami-sama\") above players' heads on your screen.",
						"false shows the normal Minecraft names. Chat and the player list are decided by the server:",
						"see showRankInNames in config/kamipath/kamipath-server.json.")
				.define("showTitles", true);
		builder.pop();
		SPEC = builder.build();
	}

	private KamiClientConfig() {
	}
}
