package com.kamipath.rank;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.nbt.CompoundTag;

/** Per-player Kami Path state: rank 0-5 and real-time power cooldowns. */
public final class KamiPlayerData {
	private int rank;
	private final Map<String, Long> readyAt = new HashMap<>();

	public int getRank() {
		return rank;
	}

	public void setRank(int rank) {
		this.rank = RankRules.clamp(rank);
	}

	public long getReadyAt(String powerId) {
		return readyAt.getOrDefault(powerId, 0L);
	}

	public void setReadyAt(String powerId, long epochMillis) {
		readyAt.put(powerId, epochMillis);
	}

	public Map<String, Long> allReadyAt() {
		return Map.copyOf(readyAt);
	}

	/** Back to a player who never set foot on the path: no rank, no cooldowns. */
	public void reset() {
		rank = RankRules.NONE;
		readyAt.clear();
	}

	public CompoundTag save() {
		CompoundTag tag = new CompoundTag();
		tag.putInt("Rank", rank);
		CompoundTag cooldowns = new CompoundTag();
		readyAt.forEach(cooldowns::putLong);
		tag.put("ReadyAt", cooldowns);
		return tag;
	}

	public void load(CompoundTag tag) {
		rank = RankRules.clamp(tag.getInt("Rank"));
		readyAt.clear();
		CompoundTag cooldowns = tag.getCompound("ReadyAt");
		for (String key : cooldowns.getAllKeys()) readyAt.put(key, cooldowns.getLong(key));
	}

	public void copyFrom(KamiPlayerData other) {
		rank = other.rank;
		readyAt.clear();
		readyAt.putAll(other.readyAt);
	}
}
