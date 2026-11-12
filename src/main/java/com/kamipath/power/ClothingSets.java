package com.kamipath.power;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import javax.annotation.Nullable;

/**
 * Groups armor item paths ({@code goku_armor_chestplate}) into outfit sets ({@code goku_armor}).
 * Pure logic; the Minecraft side only supplies the item paths.
 */
public final class ClothingSets {
	/** Piece suffixes in the order used to pick a set's icon: the chestplate first. */
	public static final List<String> PIECES = List.of("chestplate", "helmet", "leggings", "boots");

	private ClothingSets() {
	}

	/** The set an armor item path belongs to, or {@code null} if the path is not an armor piece. */
	@Nullable
	public static String setOf(String itemPath) {
		for (String piece : PIECES) {
			String suffix = "_" + piece;
			if (itemPath.endsWith(suffix) && itemPath.length() > suffix.length()) {
				return itemPath.substring(0, itemPath.length() - suffix.length());
			}
		}
		return null;
	}

	/** Every set found among the given armor item paths, sorted by id, without the denied ones. */
	public static List<String> from(Collection<String> armorItemPaths, Collection<String> denied) {
		Set<String> sets = new TreeSet<>();
		for (String path : armorItemPaths) {
			String set = setOf(path);
			if (set != null && !denied.contains(set)) sets.add(set);
		}
		return List.copyOf(sets);
	}

	/** The item path that represents a set in the picker: its chestplate, else its first existing piece. */
	@Nullable
	public static String iconPath(String set, Set<String> existingItemPaths) {
		for (String piece : PIECES) {
			String path = set + "_" + piece;
			if (existingItemPaths.contains(path)) return path;
		}
		return null;
	}
}
