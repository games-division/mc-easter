// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.bunny;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.easter.Easter;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** What the Easter Bunny remembers: when he first knew of each player, the last Easter they had eggs, and how their hunt is going. */
public final class BunnyData extends SavedData {
	/** How many eggs were hidden for someone, and how many they've found. */
	public record Hunt(int hidden, int found) {
		static final Codec<Hunt> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("hidden").forGetter(Hunt::hidden),
				Codec.INT.fieldOf("found").forGetter(Hunt::found)).apply(i, Hunt::new));
	}

	private static <T> Codec<Map<UUID, T>> byPlayer(Codec<T> codec) {
		return Codec.unboundedMap(UUIDUtil.STRING_CODEC, codec);
	}

	private static final Codec<BunnyData> CODEC = RecordCodecBuilder.create(i -> i.group(
			byPlayer(Codec.LONG).optionalFieldOf("first_seen", Map.of()).forGetter(d -> d.firstSeen),
			byPlayer(Codec.INT).optionalFieldOf("visited", Map.of()).forGetter(d -> d.visited),
			byPlayer(Codec.INT).optionalFieldOf("baskets", Map.of()).forGetter(d -> d.baskets),
			byPlayer(Hunt.CODEC).optionalFieldOf("hunts", Map.of()).forGetter(d -> d.hunts)).apply(i, BunnyData::new));
	private static final SavedDataType<BunnyData> TYPE = new SavedDataType<>(Easter.id("bunny"), BunnyData::new, CODEC, null);

	private final Map<UUID, Long> firstSeen = new HashMap<>();
	private final Map<UUID, Integer> visited = new HashMap<>();
	private final Map<UUID, Integer> baskets = new HashMap<>();
	private final Map<UUID, Hunt> hunts = new HashMap<>();

	public BunnyData() {}

	private BunnyData(Map<UUID, Long> firstSeen, Map<UUID, Integer> visited, Map<UUID, Integer> baskets, Map<UUID, Hunt> hunts) {
		this.firstSeen.putAll(firstSeen);
		this.visited.putAll(visited);
		this.baskets.putAll(baskets);
		this.hunts.putAll(hunts);
	}

	public static BunnyData get(MinecraftServer server) {
		return server.getDataStorage().computeIfAbsent(TYPE);
	}

	/** The day this player was first here: today, if they're new. */
	long firstSeen(UUID player, long today) {
		Long day = firstSeen.putIfAbsent(player, today);
		if (day == null) {
			setDirty();
			return today;
		}
		return day;
	}

	/** The year they last had eggs, or 0. */
	int visited(UUID player) {
		return visited.getOrDefault(player, 0);
	}

	void visit(UUID player, int year) {
		visited.put(player, year);
		setDirty();
	}

	/** The year their basket was last filled, or 0. */
	int basket(UUID player) {
		return baskets.getOrDefault(player, 0);
	}

	void fillBasket(UUID player, int year) {
		baskets.put(player, year);
		setDirty();
	}

	/** Starts someone's hunt. What's left of an older one doesn't count. */
	void start(UUID player, int eggs) {
		hunts.put(player, new Hunt(eggs, 0));
		setDirty();
	}

	/** One more found. Null if they have no hunt on. */
	Hunt found(UUID player) {
		Hunt hunt = hunts.computeIfPresent(player, (id, h) -> h.found() < h.hidden() ? new Hunt(h.hidden(), h.found() + 1) : null);
		setDirty();
		return hunt;
	}
}
