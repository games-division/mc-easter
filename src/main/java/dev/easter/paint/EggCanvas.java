// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.paint;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** An egg being painted. Left and right go on round the egg; top and bottom stop at the ends. */
public final class EggCanvas {
	private static final int ROUND = EggArt.ROUND, DOWN = EggArt.DOWN, UNDOS = 50;

	public enum Tool { BRUSH, BIG_BRUSH, FILL, RING, STAMP }

	/** Pictures to stamp, about their middles; and patterns that go right round, which repeat. */
	public enum Stamp {
		HEART(false, ".#.#.", "#####", "#####", ".###.", "..#.."),
		FLOWER(false, ".#.#.", "##.##", "..#..", "##.##", ".#.#."),
		STAR(false, "..#..", "#####", ".###.", ".#.#."),
		RABBIT(false, ".#.#.", ".#.#.", ".###.", "#.#.#", "#####", ".###."),
		CARROT(false, ".#.#.", "..#..", ".###.", ".###.", "..#..", "..#.."),
		CHICK(false, ".##..", "###..", ".####", ".###.", "..#.."),
		ZIGZAG(true, "#...", ".#.#", "..#."),
		WAVES(true, ".##.....", "#..#...#", "....#.#.", ".....#.."),
		DOTS(true, "#...", "..#."),
		PLAIT(true, "#..#", ".##.", "#..#");

		final boolean round;
		final String[] rows;

		Stamp(boolean round, String... rows) {
			this.round = round;
			this.rows = rows;
		}
	}

	private final char[] cells;
	private final Deque<String> undo = new ArrayDeque<>();

	public EggCanvas(String cells) {
		this.cells = cells.toCharArray();
	}

	public void load(String cells) {
		cells.getChars(0, this.cells.length, this.cells, 0);
	}

	public String cells() {
		return new String(cells);
	}

	public char at(int x, int y) {
		return cells[y * ROUND + Math.floorMod(x, ROUND)];
	}

	/** Remembers how it is now, to come back to. */
	public void mark() {
		undo.push(cells());
		if (undo.size() > UNDOS) {
			undo.removeLast();
		}
	}

	public boolean undo() {
		if (undo.isEmpty()) {
			return false;
		}
		load(undo.pop());
		return true;
	}

	public boolean canUndo() {
		return !undo.isEmpty();
	}

	public void clear() {
		java.util.Arrays.fill(cells, EggArt.BARE);
	}

	/** The cells a tool would paint from there, done this many times round the egg, as indexes. */
	public List<Integer> reach(int x, int y, Tool tool, Stamp stamp, int times) {
		boolean[] in = new boolean[cells.length];
		for (int k = 0; k < times; k++) {
			reach(in, x + k * ROUND / times, y, tool, stamp);
		}
		List<Integer> all = new ArrayList<>();
		for (int i = 0; i < in.length; i++) {
			if (in[i]) {
				all.add(i);
			}
		}
		return all;
	}

	private static void set(boolean[] in, int x, int y) {
		if (y >= 0 && y < DOWN) {
			in[y * ROUND + Math.floorMod(x, ROUND)] = true;
		}
	}

	private void reach(boolean[] in, int x, int y, Tool tool, Stamp stamp) {
		switch (tool) {
			case BRUSH -> set(in, x, y);
			case BIG_BRUSH -> {
				for (int d = -1; d <= 1; d++) {
					for (int e = -1; e <= 1; e++) {
						set(in, x + d, y + e);
					}
				}
			}
			case RING -> {
				for (int i = 0; i < ROUND; i++) {
					set(in, i, y);
				}
			}
			case FILL -> flood(in, Math.floorMod(x, ROUND), y);
			case STAMP -> {
				int wide = stamp.rows[0].length(), top = y - stamp.rows.length / 2, left = stamp.round ? x : x - wide / 2;
				for (int row = 0; row < stamp.rows.length; row++) {
					for (int i = 0; i < (stamp.round ? ROUND : wide); i++) {
						if (stamp.rows[row].charAt(i % wide) == '#') {
							set(in, left + i, top + row);
						}
					}
				}
			}
		}
	}

	private void flood(boolean[] in, int x, int y) {
		char was = at(x, y);
		Deque<int[]> next = new ArrayDeque<>();
		next.push(new int[] {x, y});
		while (!next.isEmpty()) {
			int[] c = next.pop();
			int at = c[1] * ROUND + Math.floorMod(c[0], ROUND);
			if (in[at] || cells[at] != was) {
				continue;
			}
			in[at] = true;
			next.push(new int[] {c[0] + 1, c[1]});
			next.push(new int[] {c[0] - 1, c[1]});
			if (c[1] > 0) {
				next.push(new int[] {c[0], c[1] - 1});
			}
			if (c[1] < DOWN - 1) {
				next.push(new int[] {c[0], c[1] + 1});
			}
		}
	}

	public void paint(int x, int y, Tool tool, Stamp stamp, int times, char with) {
		for (int at : reach(x, y, tool, stamp, times)) {
			cells[at] = with;
		}
	}
}
