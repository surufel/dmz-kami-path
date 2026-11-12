package com.kamipath.config;

import java.nio.file.Path;

/** Holder for the loaded server config. Reloaded when a server is about to start. */
public final class KamiConfig {
	private static volatile KamiServerConfig current = KamiServerConfig.defaults();

	private KamiConfig() {
	}

	public static KamiServerConfig get() {
		return current;
	}

	public static void reload(Path configDir) {
		current = KamiConfigIO.load(configDir.resolve("kamipath"));
	}
}
