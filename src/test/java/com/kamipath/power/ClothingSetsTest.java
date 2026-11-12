package com.kamipath.power;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

class ClothingSetsTest {
	private static final List<String> ARMOR = List.of("goku_armor_chestplate", "goku_armor_leggings", "goku_armor_boots",
			"a20_armor_helmet", "a20_armor_chestplate", "a20_armor_leggings", "a20_armor_boots",
			"odd_armor_boots", "not_a_piece");

	@Test
	void groupsArmorPiecesIntoSortedSets() {
		assertEquals(List.of("a20_armor", "goku_armor", "odd_armor"), ClothingSets.from(ARMOR, Set.of()));
	}

	@Test
	void deniedSetsAreLeftOut() {
		assertEquals(List.of("a20_armor", "odd_armor"), ClothingSets.from(ARMOR, Set.of("goku_armor")));
	}

	@Test
	void setIdIsThePathWithoutThePieceSuffix() {
		assertEquals("goku_armor", ClothingSets.setOf("goku_armor_chestplate"));
		assertNull(ClothingSets.setOf("senzu_bean"));
	}

	@Test
	void iconIsTheChestplateOrElseTheFirstPieceThatExists() {
		assertEquals("goku_armor_chestplate", ClothingSets.iconPath("goku_armor", Set.copyOf(ARMOR)));
		assertEquals("odd_armor_boots", ClothingSets.iconPath("odd_armor", Set.copyOf(ARMOR)));
		assertNull(ClothingSets.iconPath("missing_armor", Set.copyOf(ARMOR)));
	}
}
