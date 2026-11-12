package com.kamipath.wish;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/** Improves one of DragonMineZ's own wishes instead of adding a second wish for the same thing. Pure logic. */
public final class WishUpgradeRules {
	private WishUpgradeRules() {
	}

	/**
	 * A copy of the wish (as DMZ writes it in JSON) giving at least {@code count} of the item, or
	 * {@code null} when the wish does not give that item or already gives as much. Handles both an item
	 * list ({@code "items": [{"itemId", "count"}]}) and a single item ({@code "itemId", "count"}).
	 */
	public static JsonObject raiseItemCount(JsonObject wish, String itemId, int count) {
		if (wish == null || itemId == null || count < 1) return null;
		JsonObject copy = wish.deepCopy();
		boolean raised = raise(copy, itemId, count);
		JsonElement items = copy.get("items");
		if (items != null && items.isJsonArray()) {
			JsonArray array = items.getAsJsonArray();
			for (JsonElement element : array) {
				if (element.isJsonObject() && raise(element.getAsJsonObject(), itemId, count)) raised = true;
			}
		}
		return raised ? copy : null;
	}

	private static boolean raise(JsonObject entry, String itemId, int count) {
		JsonElement id = entry.get("itemId");
		if (id == null || !id.isJsonPrimitive() || !itemId.equals(id.getAsString())) return false;
		JsonElement current = entry.get("count");
		int now = current != null && current.isJsonPrimitive() && current.getAsJsonPrimitive().isNumber() ? current.getAsInt() : 1;
		if (now >= count) return false;
		entry.addProperty("count", count);
		return true;
	}
}
