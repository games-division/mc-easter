// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.hunt;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;

/** Who's found how many eggs, the most first. Of those with the same, whoever got there first is ahead. */
public final class HuntScores {
	public record Score(UUID player, String name, int eggs) {
		static final Codec<Score> CODEC = RecordCodecBuilder.create(i -> i.group(UUIDUtil.CODEC.fieldOf("player").forGetter(Score::player),
				Codec.STRING.fieldOf("name").forGetter(Score::name), Codec.INT.fieldOf("eggs").forGetter(Score::eggs)).apply(i, Score::new));
	}

	private final List<Score> scores = new ArrayList<>();

	public List<Score> list() {
		return scores;
	}

	void clear() {
		scores.clear();
	}

	void set(List<Score> all) {
		scores.clear();
		scores.addAll(all);
	}

	/** One more for this player. Returns how many that makes. */
	int add(UUID player, String name) {
		int at = 0;
		while (at < scores.size() && !scores.get(at).player().equals(player)) {
			at++;
		}
		Score now = new Score(player, name, at < scores.size() ? scores.remove(at).eggs() + 1 : 1);
		at = Math.min(at, scores.size());
		while (at > 0 && scores.get(at - 1).eggs() < now.eggs()) {
			at--;
		}
		scores.add(at, now);
		return now.eggs();
	}

	/** The place of the score there, from 1: the same number of eggs is the same place. */
	public int place(int at) {
		while (at > 0 && scores.get(at - 1).eggs() == scores.get(at).eggs()) {
			at--;
		}
		return at + 1;
	}

	public int total() {
		return scores.stream().mapToInt(Score::eggs).sum();
	}
}
