package com.kamipath.wish;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

class WishUpgradeRulesTest {
	private static final String SENZU = "dragonminez:senzu_bean";

	private static JsonObject json(String text) {
		return JsonParser.parseString(text).getAsJsonObject();
	}

	@Test
	void raisesTheCountOfTheItemInAnItemList() {
		JsonObject wish = json("{\"name\":\"n\",\"description\":\"d\",\"type\":\"item_list_wish\","
				+ "\"items\":[{\"itemType\":\"generic_item\",\"itemId\":\"dragonminez:senzu_bean\",\"count\":16}]}");
		JsonObject raised = WishUpgradeRules.raiseItemCount(wish, SENZU, 32);
		assertEquals(32, raised.getAsJsonArray("items").get(0).getAsJsonObject().get("count").getAsInt());
		assertEquals("n", raised.get("name").getAsString());
		// The wish passed in is left as it was.
		assertEquals(16, wish.getAsJsonArray("items").get(0).getAsJsonObject().get("count").getAsInt());
	}

	@Test
	void raisesASingleItemWish() {
		JsonObject wish = json("{\"name\":\"n\",\"description\":\"d\",\"type\":\"item\",\"itemId\":\"dragonminez:senzu_bean\",\"count\":8}");
		assertEquals(32, WishUpgradeRules.raiseItemCount(wish, SENZU, 32).get("count").getAsInt());
	}

	@Test
	void otherItemsInTheSameWishAreUntouched() {
		JsonObject wish = json("{\"type\":\"item_list_wish\",\"items\":["
				+ "{\"itemId\":\"minecraft:apple\",\"count\":1},{\"itemId\":\"dragonminez:senzu_bean\",\"count\":16}]}");
		JsonObject raised = WishUpgradeRules.raiseItemCount(wish, SENZU, 32);
		assertEquals(1, raised.getAsJsonArray("items").get(0).getAsJsonObject().get("count").getAsInt());
		assertEquals(32, raised.getAsJsonArray("items").get(1).getAsJsonObject().get("count").getAsInt());
	}

	@Test
	void aWishWithoutTheItemIsNotAnUpgradeTarget() {
		assertNull(WishUpgradeRules.raiseItemCount(json("{\"type\":\"tps\",\"amount\":5}"), SENZU, 32));
		assertNull(WishUpgradeRules.raiseItemCount(
				json("{\"type\":\"item_list_wish\",\"items\":[{\"itemId\":\"minecraft:apple\",\"count\":1}]}"), SENZU, 32));
	}

	@Test
	void aWishThatAlreadyGivesAsMuchIsNeverLowered() {
		JsonObject wish = json("{\"type\":\"item_list_wish\",\"items\":[{\"itemId\":\"dragonminez:senzu_bean\",\"count\":64}]}");
		assertNull(WishUpgradeRules.raiseItemCount(wish, SENZU, 32));
	}
}
