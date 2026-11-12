package com.kamipath.seat;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** World-level Kami state, stored on the Overworld. */
public final class KamiSeatData extends SavedData {
	private static final String NAME = "kamipath_seat";

	private final List<KamiRecord> kamis = new ArrayList<>();
	/** Offline player -> alignment group the queued revive is limited to. */
	private final Map<UUID, String> pendingRevives = new HashMap<>();
	private final Map<UUID, String> knownPlayers = new HashMap<>();
	/** Player -> wish unlock keys they earned through quests. Kept when the title is lost. */
	private final Map<UUID, Set<String>> wishUnlocks = new HashMap<>();

	public static KamiSeatData get(MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(KamiSeatData::load, KamiSeatData::new, NAME);
	}

	public List<KamiRecord> kamis() {
		return List.copyOf(kamis);
	}

	public Optional<KamiRecord> find(UUID uuid) {
		return kamis.stream().filter(k -> k.uuid().equals(uuid)).findFirst();
	}

	public void put(KamiRecord record) {
		kamis.removeIf(k -> k.uuid().equals(record.uuid()));
		kamis.add(record);
		setDirty();
	}

	public boolean remove(UUID uuid) {
		boolean removed = kamis.removeIf(k -> k.uuid().equals(uuid));
		if (removed) setDirty();
		return removed;
	}

	public void clearKamis() {
		if (!kamis.isEmpty()) {
			kamis.clear();
			setDirty();
		}
	}

	public Set<UUID> pendingRevives() {
		return Set.copyOf(pendingRevives.keySet());
	}

	/** Queues a revive for an offline player; {@code group} limits it by alignment (see AlignmentRules). */
	public void addPendingRevive(UUID uuid, String group) {
		pendingRevives.put(uuid, group == null ? "" : group);
		setDirty();
	}

	/** @return the alignment group of the queued revive, or {@code null} if none was queued. */
	public String takePendingRevive(UUID uuid) {
		String group = pendingRevives.remove(uuid);
		if (group != null) setDirty();
		return group;
	}

	public Map<UUID, Set<String>> wishUnlocks() {
		Map<UUID, Set<String>> copy = new HashMap<>();
		wishUnlocks.forEach((uuid, keys) -> copy.put(uuid, Set.copyOf(keys)));
		return copy;
	}

	public Set<String> unlocksOf(UUID uuid) {
		return Set.copyOf(wishUnlocks.getOrDefault(uuid, Set.of()));
	}

	/** @return false if the player already had this unlock. */
	public boolean addUnlock(UUID uuid, String key) {
		boolean added = wishUnlocks.computeIfAbsent(uuid, id -> new java.util.TreeSet<>()).add(key);
		if (added) setDirty();
		return added;
	}

	public boolean removeUnlock(UUID uuid, String key) {
		Set<String> keys = wishUnlocks.get(uuid);
		boolean removed = keys != null && keys.remove(key);
		if (removed) setDirty();
		return removed;
	}

	public Map<UUID, String> knownPlayers() {
		return Map.copyOf(knownPlayers);
	}

	public void rememberPlayer(UUID uuid, String name) {
		if (!name.equals(knownPlayers.put(uuid, name))) setDirty();
	}

	public static KamiSeatData load(CompoundTag tag) {
		KamiSeatData data = new KamiSeatData();
		ListTag kamiList = tag.getList("Kamis", Tag.TAG_COMPOUND);
		for (int i = 0; i < kamiList.size(); i++) {
			CompoundTag k = kamiList.getCompound(i);
			if (!k.hasUUID("Id")) continue;
			data.kamis.add(new KamiRecord(k.getUUID("Id"), k.getString("Name"), k.getLong("Since"),
					k.getBoolean("Alive"), k.getBoolean("Good"), k.getLong("SuspendedAt")));
		}
		ListTag revives = tag.getList("PendingRevives", Tag.TAG_COMPOUND);
		for (int i = 0; i < revives.size(); i++) {
			CompoundTag r = revives.getCompound(i);
			if (r.hasUUID("Id")) data.pendingRevives.put(r.getUUID("Id"), r.getString("Group"));
		}
		ListTag known = tag.getList("KnownPlayers", Tag.TAG_COMPOUND);
		for (int i = 0; i < known.size(); i++) {
			CompoundTag p = known.getCompound(i);
			if (p.hasUUID("Id")) data.knownPlayers.put(p.getUUID("Id"), p.getString("Name"));
		}
		ListTag unlocks = tag.getList("WishUnlocks", Tag.TAG_COMPOUND);
		for (int i = 0; i < unlocks.size(); i++) {
			CompoundTag u = unlocks.getCompound(i);
			if (!u.hasUUID("Id")) continue;
			Set<String> keys = new java.util.TreeSet<>();
			ListTag keyList = u.getList("Keys", Tag.TAG_STRING);
			for (int k = 0; k < keyList.size(); k++) keys.add(keyList.getString(k));
			data.wishUnlocks.put(u.getUUID("Id"), keys);
		}
		return data;
	}

	@Override
	public CompoundTag save(CompoundTag tag) {
		ListTag kamiList = new ListTag();
		for (KamiRecord record : kamis) {
			CompoundTag k = new CompoundTag();
			k.putUUID("Id", record.uuid());
			k.putString("Name", record.name());
			k.putLong("Since", record.sinceMs());
			k.putBoolean("Alive", record.alive());
			k.putBoolean("Good", record.good());
			k.putLong("SuspendedAt", record.suspendedAtGameTime());
			kamiList.add(k);
		}
		tag.put("Kamis", kamiList);
		ListTag revives = new ListTag();
		pendingRevives.forEach((uuid, group) -> {
			CompoundTag r = new CompoundTag();
			r.putUUID("Id", uuid);
			r.putString("Group", group);
			revives.add(r);
		});
		tag.put("PendingRevives", revives);
		ListTag known = new ListTag();
		knownPlayers.forEach((uuid, name) -> {
			CompoundTag p = new CompoundTag();
			p.putUUID("Id", uuid);
			p.putString("Name", name);
			known.add(p);
		});
		tag.put("KnownPlayers", known);
		ListTag unlocks = new ListTag();
		wishUnlocks.forEach((uuid, keys) -> {
			CompoundTag u = new CompoundTag();
			u.putUUID("Id", uuid);
			ListTag keyList = new ListTag();
			for (String key : keys) keyList.add(net.minecraft.nbt.StringTag.valueOf(key));
			u.put("Keys", keyList);
			unlocks.add(u);
		});
		tag.put("WishUnlocks", unlocks);
		return tag;
	}
}
