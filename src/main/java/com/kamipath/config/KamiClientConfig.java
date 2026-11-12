package com.kamipath.config;

import net.minecraftforge.common.ForgeConfigSpec;

/** Per-player client settings. */
public final class KamiClientConfig {
	public static final ForgeConfigSpec SPEC;
	public static final ForgeConfigSpec.IntValue HUD_X;
	public static final ForgeConfigSpec.IntValue HUD_Y;

	static {
		ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
		builder.push("kiLocateHud");
		HUD_X = builder.comment("Horizontal offset of the Ki Locate compass from the screen centre, in pixels.")
				.defineInRange("hudX", 0, -2000, 2000);
		HUD_Y = builder.comment("Distance of the Ki Locate compass from the top of the screen, in pixels.")
				.defineInRange("hudY", 28, 0, 2000);
		builder.pop();
		SPEC = builder.build();
	}

	private KamiClientConfig() {
	}
}
