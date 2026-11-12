package com.kamipath.power;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

public final class PowerRegistry {
	private static final Map<String, KamiPower> POWERS = new LinkedHashMap<>();

	private PowerRegistry() {
	}

	public static void register(KamiPower power) {
		POWERS.put(power.id(), power);
	}

	public static KamiPower get(String id) {
		return POWERS.get(id);
	}

	public static Collection<KamiPower> all() {
		return POWERS.values();
	}

	public static void registerDefaults() {
		register(new KiLocatePower());
		register(new HealOthersPower());
		register(new CreateWeightsPower());
		register(new CreateClothingPower());
		register(new KamiBlessPower());
		register(new ReunitePower());
		register(new ClaimSeatPower());
	}
}
