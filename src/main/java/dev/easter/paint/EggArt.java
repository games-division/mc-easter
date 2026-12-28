// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.paint;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.DyeColor;

/**
 * What's painted on an egg (DESIGN section 5). The cells go round the egg from left to right, as you look at it, and
 * down it from the top, a letter each: {@code a} to {@code p} for the dyes, or a dot for bare shell. The middle of the
 * picture is the egg's front.
 */
public record EggArt(int shell, String cells, String painter) {
	public static final int ROUND = 32, DOWN = 14;
	public static final char BARE = '.';
	/** White, brown and blue, as the eggs chickens lay. */
	private static final int[] SHELLS = {0xFFF8EC, 0xC98F62, 0x9CC9C2};
	public static final EggArt BLANK = new EggArt(0, String.valueOf(BARE).repeat(ROUND * DOWN), "");

	static final Codec<String> CELLS = Codec.STRING.validate(s -> valid(s) ? DataResult.success(s) : DataResult.error(() -> "Not an egg's painting"));
	public static final Codec<EggArt> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.intRange(0, SHELLS.length - 1).optionalFieldOf("shell", 0).forGetter(EggArt::shell),
			CELLS.fieldOf("cells").forGetter(EggArt::cells), Codec.string(0, 64).optionalFieldOf("painter", "").forGetter(EggArt::painter)).apply(i, EggArt::new));
	public static final StreamCodec<ByteBuf, EggArt> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, EggArt::shell,
			ByteBufCodecs.stringUtf8(ROUND * DOWN), EggArt::cells, ByteBufCodecs.stringUtf8(64), EggArt::painter, EggArt::new);

	public static boolean valid(String cells) {
		return cells.length() == ROUND * DOWN && cells.chars().allMatch(c -> c == BARE || c >= 'a' && c < 'a' + DyeColor.VALUES.size());
	}

	public static char letter(DyeColor dye) {
		return (char) ('a' + dye.getId());
	}

	/** The colour a cell is seen in. */
	public static int colour(char cell, int shell) {
		return cell == BARE ? SHELLS[Math.floorMod(shell, SHELLS.length)] : DyeColor.byId(cell - 'a').getTextureDiffuseColor() & 0xFFFFFF;
	}

	public int colour(int round, int down) {
		return colour(cells.charAt(down * ROUND + round), shell);
	}

	/** The dyes in a painting. */
	public static Set<DyeColor> dyes(String cells) {
		Set<DyeColor> dyes = EnumSet.noneOf(DyeColor.class);
		cells.chars().filter(c -> c != BARE).distinct().forEach(c -> dyes.add(DyeColor.byId(c - 'a')));
		return dyes;
	}
}
