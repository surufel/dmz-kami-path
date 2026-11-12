package com.kamipath.wish;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.dragonminez.common.wish.Wish;
import com.kamipath.wish.types.AlignmentSetWish;
import com.kamipath.wish.types.DivineBoonWish;
import com.kamipath.wish.types.FreshStartWish;
import com.kamipath.wish.types.HarvestWish;
import com.kamipath.wish.types.RaceChangeWish;
import com.kamipath.wish.types.RestoreEarthWish;
import com.kamipath.wish.types.RestoreTechniqueWish;
import com.kamipath.wish.types.ReviveAllWish;
import com.kamipath.wish.types.ReviveNamedWish;
import com.kamipath.wish.types.SafePassageWish;

/**
 * Addon wish types. DMZ hardcodes its wish types, so a small mixin on its type lookup consults this
 * registry first. (Follow-up worth upstreaming to DMZ: a public WishTypeRegistry.)
 */
public final class KamiWishTypes {
	public static final String PREFIX = "kamipath:";
	private static final Map<String, Class<? extends Wish>> TYPES = new ConcurrentHashMap<>();

	private KamiWishTypes() {
	}

	public static void register(String type, Class<? extends Wish> wishClass) {
		TYPES.put(type, wishClass);
	}

	public static Class<? extends Wish> classFor(String type) {
		return type == null ? null : TYPES.get(type);
	}

	public static void registerDefaults() {
		register(GatedWish.TYPE, GatedWish.class);
		register(ReviveAllWish.TYPE, ReviveAllWish.class);
		register(ReviveNamedWish.TYPE, ReviveNamedWish.class);
		register(DivineBoonWish.TYPE, DivineBoonWish.class);
		register(RestoreEarthWish.TYPE, RestoreEarthWish.class);
		register(HarvestWish.TYPE, HarvestWish.class);
		register(FreshStartWish.TYPE, FreshStartWish.class);
		register(AlignmentSetWish.TYPE, AlignmentSetWish.class);
		register(RestoreTechniqueWish.TYPE, RestoreTechniqueWish.class);
		register(SafePassageWish.TYPE, SafePassageWish.class);
		register(RaceChangeWish.TYPE, RaceChangeWish.class);
		WishChoices.registerDefaults();
	}
}
