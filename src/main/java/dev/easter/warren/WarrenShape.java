// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.warren;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * The shape of the Easter Bunny's home (DESIGN section 4): a mound with a door, a long winding path down, and one vast
 * cavern. Only sums, nothing of the game's, so that every chunk works out its own part of it and gets the same answer.
 *
 * <p>Local coordinates: the mound is at 0, 0 with its door to the west (-x); the path winds about to the east, then
 * comes back under itself to the cavern, which lies under the mound and to the west. South of that (+z), down a hall
 * beside the conveyor, is the egg store. Small caves with treasure lead off both. All within 128 blocks of the mound, as
 * far as a structure can reach.
 */
public final class WarrenShape {
	/** Middle of the cavern, and half its length and width. */
	static final int MIDDLE = -51, LONG = 67, WIDE = 50;
	/** Floor to roof in the middle. */
	public static final int HIGH = 46;
	/** How far above the cavern's floor the path comes out. */
	static final int GALLERY = 20;
	/** The farthest any of it gets from the mound. */
	public static final int REACH = 124;
	/** From the edge of the mound to this far along, the mound covers the path; past it there has to be ground above. */
	static final int MOUND_FRONT = 12, MOUND_BACK = 40, MOUND_SIDE = 13, MOUND_HIGH = 10;
	static final int DOOR = -9;

	/** The egg factory's floor (DESIGN section 4): dead level, and nothing else grows or stands there. */
	static final int FACTORY_WEST = -97, FACTORY_EAST = -30, FACTORY_NORTH = -10, FACTORY_SOUTH = 16;

	/** The egg store: its middle, half its length and width, and its height. The same floor as the cavern. */
	static final int STORE_X = -73, STORE_Z = 89, STORE_LONG = 40, STORE_WIDE = 25, STORE_HIGH = 26;
	/** Its dead level part, where the shelves are. */
	static final int SHELVES_WEST = -103, SHELVES_EAST = -54, SHELVES_NORTH = 73, SHELVES_SOUTH = 96;
	/** The hall between the two, with the conveyor down the middle, and half its width. */
	public static final int HALL_X = -97, HALL_END = 80;
	static final double HALL_WIDE = 4.4;

	private static final double[][] WINDING = {{-16, 0}, {-6, 0}, {10, 0}, {32, 8}, {50, -6}, {57, -28}, {77, -37}, {96, -20}, {85, 0}, {95, 24}, {78, 42},
			{57, 36}, {51, 17}, {34, 2}, {17, 0}, {4, 0}, {-5, 16}, {-15, 10}, {-13, -11}, {-27, -20}, {-45, -17}, {-63, -17}, {-84, -17}, {-104, -13}};
	/** Which of those the path arrives in the cavern at, and gets down to its floor at. */
	private static final int ARRIVES = 14, DOWN = 19;
	private static final double STEP = 0.5;

	/** The way into the cavern: an arch in the shape of an egg, in a rock face at this x, and how thick it is. */
	static final int GATE = 9, GATE_DEEP = 3;
	/** How high the opening is, how far below your feet the egg goes, and half its width. */
	private static final double GATE_HIGH = 10.6, GATE_LOW = 1.6, GATE_WIDE = 4.4;

	/** A point on the path: how far along it is, and how high your feet are. */
	record Sample(double x, double z, double y, double s) {}

	/** An open space in one column. {@code feet} is in half blocks: odd means there's a slab to stand on. {@code top} is the first solid block over it. */
	public record Gap(int feet, int top, boolean cavern, double s, double off) {
		/** The highest whole block underfoot. */
		public int ground() {
			return Math.floorDiv(feet, 2) - 1;
		}

		public boolean slab() {
			return (feet & 1) != 0;
		}

		/** The lowest block that's all air. */
		public int bottom() {
			return ground() + (slab() ? 2 : 1);
		}
	}

	/** A pillar in the shape of a rabbit, holding up the roof. It looks towards {@code towardsX, towardsZ}, one of the four ways. */
	record Pillar(double x, double z, int towardsX, int towardsZ, int foot, int top) {
		int high() {
			return top - foot;
		}
	}

	/** Where the rabbits stand, and which way they look. The last two are in the egg store. */
	private static final int[][] RABBITS = {{-88, -32, 0, 1}, {-67, -35, 0, 1}, {-45, -36, 0, 1}, {-24, -35, 0, 1}, {-42, 40, 0, -1},
			{-84, 39, 0, -1}, {-103, -1, 1, 0}, {-88, 110, 0, -1}, {-66, 110, 0, -1}};

	/** A small cave with treasure in it: a passage from its mouth, then a round room of this radius. {@code level}: the highest
	 * block of its floor. {@code fall}: 1 if it's behind the waterfall, 2 behind the chocolate falls, or 0. */
	public record Cave(int kind, int fall, double mouthX, double mouthZ, int x, int z, double r, int level) {
		/** How far this is from the passage. */
		double offPassage(double px, double pz) {
			double dx = x - mouthX, dz = z - mouthZ, t = ((px - mouthX) * dx + (pz - mouthZ) * dz) / (dx * dx + dz * dz);
			t = Math.min(1, Math.max(0, t));
			return Math.hypot(px - mouthX - t * dx, pz - mouthZ - t * dz);
		}

		double offMiddle(double px, double pz) {
			return Math.hypot(px - x, pz - z);
		}
	}

	private static final double PASSAGE = 1.7;
	public record Tree(int x, int z, int trunk, double r, int kind) {}

	final long seed;
	public final int surface;
	public final int floor;
	final List<Sample> path = new ArrayList<>();
	private final Map<Long, List<Sample>> near = new HashMap<>();
	final List<Pillar> pillars = new ArrayList<>();
	public final List<Tree> trees = new ArrayList<>();
	public final List<Cave> caves = new ArrayList<>();
	/** How far along the path arrives in the cavern, and reaches its floor. */
	double arrives, down;
	/** The middle of the arch, and how high your feet are in it. */
	int gateZ, gateFeet;

	/** @param surface the highest block of the ground at the mound; @param floor the highest block of the cavern's floor */
	public WarrenShape(long seed, int surface, int floor) {
		this.seed = seed;
		this.surface = surface;
		this.floor = floor;
		wind();
		gateFeet = floor + 1 + GALLERY;
		gateZ = (int) Math.round(path.stream().filter(p -> p.s > arrives - 10).min((a, b) -> Double.compare(Math.abs(a.x - GATE - 1), Math.abs(b.x - GATE - 1))).orElseThrow().z);
		Random random = new Random(seed ^ 0x9E3779B97F4A7C15L);
		dig(new Random(seed ^ 0x5DEECE66DL));
		for (int[] p : RABBITS) {
			double x = p[0] + random.nextInt(3) - 1, z = p[1] + random.nextInt(3) - 1;
			Pillar rabbit = new Pillar(x, z, p[2], p[3], (int) Math.round(ground(x, z)), (int) Math.round(roof(x, z)));
			if (edge(x, z) < 0.95 && rabbit.high() >= 13) { // the walls wander
				pillars.add(rabbit);
			}
		}
		for (int i = 0; i < 900 && trees.size() < 44; i++) {
			int x = (int) (MIDDLE + (random.nextDouble() * 2 - 1) * LONG), z = (int) ((random.nextDouble() * 2 - 1) * WIDE);
			int trunk = 4 + random.nextInt(4), kind = random.nextInt(3);
			double r = 2.4 + random.nextDouble() * 1.3;
			boolean factory = offFactory(x, z) < 4;
			boolean view = x > -30 && Math.abs(z) < 20;
			if (main(x, z) < 0.88 && !factory && !view && offPath(x, z) > 5 && water(x, z) < -2 && !fallRock(x, z, 5) && roof(x, z) - ground(x, z) > trunk + 8
					&& pillars.stream().allMatch(p -> Math.hypot(p.x - x, p.z - z) > 13)
					&& caves.stream().allMatch(c -> c.offPassage(x, z) > 6)
					&& trees.stream().allMatch(t -> Math.hypot(t.x - x, t.z - z) > 6)) {
				trees.add(new Tree(x, z, trunk, r, kind));
			}
		}
	}

	// ---- the small caves

	/** The looks a cave can have: see WarrenPiece.furnish. */
	private static final int GOLD = 0, CELLAR = 3;

	/**
	 * Digs the small caves: anywhere in the walls there's room, so that no two Warrens have them in the same places.
	 * Four to six off the cavern and two or three off the store where they'll fit, and perhaps one behind each fall.
	 */
	private void dig(Random random) {
		List<Integer> looks = new ArrayList<>();
		for (int i = 0; i < 2; i++) {
			List<Integer> all = new ArrayList<>(List.of(0, 1, 2, 3, 4, 5));
			Collections.shuffle(all, random);
			looks.addAll(all);
		}
		if (random.nextBoolean()) {
			caves.add(new Cave(GOLD, 1, POND_X, FALL_Z, POND_X, FALL_Z + 10, 5.4, floor));
			looks.remove((Integer) GOLD);
		}
		if (random.nextBoolean()) {
			caves.add(new Cave(CELLAR, 2, POUR_X + 1, POUR_Z, POUR_X + 9, POUR_Z, 5.2, floor));
			looks.remove((Integer) CELLAR);
		}
		int before = caves.size(), first = 4 + random.nextInt(3), second = 2 + random.nextInt(2);
		for (int i = 0; i < 700 && caves.size() < before + first; i++) {
			tryCave(random, looks, false);
		}
		before = caves.size();
		for (int i = 0; i < 700 && caves.size() < before + second; i++) {
			tryCave(random, looks, true);
		}
	}

	/** Picks a place in the wall and digs a cave there if it's clear of everything else and can be walked to. */
	private void tryCave(Random random, List<Integer> looks, boolean store) {
		double way = random.nextDouble() * 2 * Math.PI, ux = Math.cos(way), uz = Math.sin(way), wall = 0, mouth = 0;
		int midX = store ? STORE_X : MIDDLE, midZ = store ? STORE_Z : 0;
		for (double t = 10; t < 75 && wall == 0; t += 0.5) {
			double edge = store ? store(midX + ux * t, midZ + uz * t) : main(midX + ux * t, midZ + uz * t);
			if (edge < 0.9) {
				mouth = t;
			} else if (edge >= 1) {
				wall = t;
			}
		}
		double mx = midX + ux * mouth, mz = midZ + uz * mouth, r = 4.7 + random.nextDouble() * 1.4;
		double turn = way + (random.nextDouble() * 2 - 1) * 0.9, far = wall - mouth + 4 + r + random.nextDouble() * 8;
		int x = (int) Math.round(mx + Math.cos(turn) * far), z = (int) Math.round(mz + Math.sin(turn) * far);
		Cave cave = new Cave(looks.getFirst(), 0, mx, mz, x, z, r, (int) Math.round(lie(mx, mz)));
		if (wall == 0 || !clear(cave)) {
			return;
		}
		caves.add(cave);
		if (canWalk(cave)) {
			looks.removeFirst();
		} else {
			caves.removeLast();
		}
	}

	private boolean clear(Cave c) {
		double mx = c.mouthX, mz = c.mouthZ;
		if (c.x - c.r < 7 - REACH || c.x + c.r > REACH - 6 || Math.abs(c.z) + c.r > REACH - 3 || water(mx, mz) > -9 || chocolate(mx, mz) > -9 || offFactory(mx, mz) < 8
				|| fallRock(mx, mz, 7) || Math.abs(mz - POUR_Z) < 11 && mx > POUR_X - 9 || mx > GATE - 5) {
			return false;
		}
		for (int k = 0; k < 32; k++) { // rock all round the room, and between it and the falls' own rock
			double a = k * Math.PI / 16, px = c.x + Math.cos(a) * (c.r + 2.5), pz = c.z + Math.sin(a) * (c.r + 2.5);
			if (edge(px, pz) < 1 || offFactory(px, pz) < 3 || fallRock(px, pz, 3) || Math.abs(pz - POUR_Z) < 9 && px > POUR_X - 2 && px < POUR_X + 18) {
				return false;
			}
		}
		for (int[] rabbit : RABBITS) {
			if (c.offPassage(rabbit[0], rabbit[1]) < 8) {
				return false;
			}
		}
		for (Sample p : path) {
			double off = Math.min(c.offPassage(p.x, p.z), c.offMiddle(p.x, p.z) - c.r);
			if (off < (p.s < arrives ? 7 : 11) && p.y < c.level + c.r + 13) {
				return false;
			}
		}
		for (Cave o : caves) {
			if (Math.hypot(o.x - c.x, o.z - c.z) < o.r + c.r + 5 || Math.hypot(o.mouthX - mx, o.mouthZ - mz) < 18) {
				return false;
			}
			for (int k = 0; k <= 8; k++) {
				double t = k / 8.0;
				if (o.offPassage(mx + (c.x - mx) * t, mz + (c.z - mz) * t) < 12 || c.offPassage(o.mouthX + (o.x - o.mouthX) * t, o.mouthZ + (o.z - o.mouthZ) * t) < 12) {
					return false;
				}
			}
		}
		return true;
	}

	/** Whether there's a way from its mouth to the open floor, within 26 blocks and round the stone rabbits, with nothing steeper than a block at a time. */
	private boolean canWalk(Cave c) {
		int x = (int) Math.round(c.mouthX), z = (int) Math.round(c.mouthZ);
		Map<Long, Integer> been = new HashMap<>(); // and how high the ground is
		Deque<int[]> todo = new ArrayDeque<>();
		todo.add(new int[] {x, z});
		been.put((long) x << 32 | z & 0xFFFFFFFFL, (int) Math.round(ground(x, z)));
		while (!todo.isEmpty()) {
			int[] at = todo.poll();
			int from = been.get((long) at[0] << 32 | at[1] & 0xFFFFFFFFL);
			if (from <= floor + 1 && edge(at[0], at[1]) < 0.72) {
				return true;
			}
			for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
				int nx = at[0] + d[0], nz = at[1] + d[1];
				long key = (long) nx << 32 | nz & 0xFFFFFFFFL;
				if (been.containsKey(key) || Math.abs(nx - x) > 26 || Math.abs(nz - z) > 26 || edge(nx, nz) > 0.95 || cliff(nx, floor + 3, nz)
						|| Arrays.stream(RABBITS).anyMatch(p -> Math.hypot(p[0] - nx, p[1] - nz) < 7)) {
					continue;
				}
				int to = (int) Math.round(ground(nx, nz));
				if (Math.abs(to - from) <= 1) {
					been.put(key, to);
					todo.add(new int[] {nx, nz});
				}
			}
		}
		return false;
	}

	/** How far this is from the way in to the nearest cave that isn't behind a fall. */
	double offMouth(double x, double z) {
		return caves.stream().filter(c -> c.fall == 0).mapToDouble(c -> Math.hypot(c.mouthX - x, c.mouthZ - z)).min().orElse(99);
	}

	// ---- the path

	private void wind() {
		Random random = new Random(seed);
		double[][] p = new double[WINDING.length][];
		for (int i = 0; i < p.length; i++) {
			double wander = i > 3 && i < 13 ? 4 : i > 18 ? 2 : 0;
			p[i] = new double[] {WINDING[i][0] + (random.nextDouble() * 2 - 1) * wander, WINDING[i][1] + (random.nextDouble() * 2 - 1) * wander};
		}
		List<double[]> flat = new ArrayList<>(); // x, z, s
		double s = 0, since = 0;
		double[] last = p[0];
		flat.add(new double[] {last[0], last[1], 0});
		for (int i = 0; i + 1 < p.length; i++) {
			if (i == ARRIVES) {
				arrives = s;
			} else if (i == DOWN) {
				down = s;
			}
			double[] a = p[Math.max(0, i - 1)], b = p[i], c = p[i + 1], d = p[Math.min(p.length - 1, i + 2)];
			for (int k = 1; k <= 400; k++) {
				double t = k / 400.0;
				double[] q = {bend(a[0], b[0], c[0], d[0], t), bend(a[1], b[1], c[1], d[1], t)};
				double far = Math.hypot(q[0] - last[0], q[1] - last[1]);
				s += far;
				since += far;
				if (since >= STEP) {
					flat.add(new double[] {q[0], q[1], s});
					since = 0;
				}
				last = q;
			}
		}
		for (double[] f : flat) {
			Sample sample = new Sample(f[0], f[1], height(f[2]), f[2]);
			path.add(sample);
			near.computeIfAbsent(bucket(f[0], f[1]), key -> new ArrayList<>()).add(sample);
		}
	}

	private static double bend(double a, double b, double c, double d, double t) {
		return 0.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t * t * t);
	}

	/** How high your feet are this far along: level at the door, a steady slope, a landing with the view, then down the hill. */
	private double height(double s) {
		double top = surface + 1, gallery = floor + 1 + GALLERY, bottom = floor + 1;
		double from = 12, landing = arrives + 11;
		if (s < from) {
			return top;
		} else if (s < arrives) {
			return top + (gallery - top) * (s - from) / (arrives - from);
		} else if (s < landing) {
			return gallery;
		} else if (s < down) {
			return gallery + (bottom - gallery) * (s - landing) / (down - landing);
		}
		return bottom;
	}

	/** How long the path is, from the door to the cavern. */
	public double length() {
		return arrives;
	}

	/** The steepest of the two slopes, in blocks down for each along. */
	public double steepness() {
		return Math.max((surface - floor - GALLERY) / (arrives - 12), GALLERY / (down - arrives - 11));
	}

	private static long bucket(double x, double z) {
		return ((long) Math.floorDiv((int) Math.floor(x), 8) << 32) | (Math.floorDiv((int) Math.floor(z), 8) & 0xFFFFFFFFL);
	}

	/** Everything on the path within a bucket (8 blocks) of here, in order. */
	private List<Sample> around(double x, double z) {
		List<Sample> found = new ArrayList<>();
		for (int i = -1; i <= 1; i++) {
			for (int j = -1; j <= 1; j++) {
				found.addAll(near.getOrDefault(bucket(x + i * 8, z + j * 8), List.of()));
			}
		}
		found.sort((a, b) -> Double.compare(a.s, b.s));
		return found;
	}

	/** The nearest point of the path once it's in the cavern, or null if it's more than 8 blocks off. */
	private Sample trail(double x, double z) {
		Sample best = null;
		double least = 64;
		for (Sample p : around(x, z)) {
			double d = (p.x - x) * (p.x - x) + (p.z - z) * (p.z - z);
			if (p.s >= arrives - 14 && d < least) {
				least = d;
				best = p;
			}
		}
		return best;
	}

	private double offPath(double x, double z) {
		double least = 1e9;
		for (Sample p : path) {
			if (p.s >= arrives - 14) {
				least = Math.min(least, Math.hypot(p.x - x, p.z - z));
			}
		}
		return least;
	}

	// ---- the cavern

	/** 0 in the middle of the cavern or the egg store, whichever this is nearer the middle of, and 1 at its wall. */
	double edge(double x, double z) {
		return Math.min(main(x, z), store(x, z));
	}

	private double main(double x, double z) {
		if (x < 5 - REACH) {
			return 2; // as far as a structure can reach
		}
		double wander = 0.15 + 0.85 * smooth(12, 32, Math.hypot(x - GATE, z)); // room for the arch, always
		return oval(Math.abs(x - MIDDLE) / LONG, Math.abs(z) / WIDE) + (noise(x / 19, z / 19, 1) * 0.11 + noise(x / 7, z / 7, 2) * 0.035) * wander;
	}

	private double store(double x, double z) {
		if (x < 5 - REACH) {
			return 2;
		}
		return oval(Math.abs(x - STORE_X) / STORE_LONG, Math.abs(z - STORE_Z) / STORE_WIDE) + noise(x / 15, z / 15, 30) * 0.06 + noise(x / 6, z / 6, 31) * 0.03;
	}

	private static double oval(double u, double w) {
		return Math.pow(Math.pow(u, 2.4) + Math.pow(w, 2.4), 1 / 2.4);
	}

	boolean inStore(double x, double z) {
		return store(x, z) < main(x, z);
	}

	double roof(double x, double z) {
		double d = Math.min(1, Math.max(0, edge(x, z)));
		int low = inStore(x, z) ? 6 : 7, high = inStore(x, z) ? STORE_HIGH : HIGH;
		double made = floor + low + (high - low) * Math.sqrt(1 - Math.pow(d, 5)) + noise(x / 9, z / 9, 3) * 2.5 - 1;
		return Math.max(made, floor + GALLERY + 18 - 18 * smooth(9, 24, Math.hypot(x - GATE, z)) + noise(x / 4, z / 4, 43)); // clear of the arch
	}

	/** The highest block of the ground, before it's rounded. */
	double ground(double x, double z) {
		double g = lie(x, z);
		for (Cave c : caves) { // level with the passages that lead off it, and the caves behind the falls
			g = c.level + (g - c.level) * smooth(PASSAGE, 7, Math.min(c.offPassage(x, z), c.offMiddle(x, z) - c.r));
		}
		return Math.max(g, floor);
	}

	/** The lie of the land, but for the caves. */
	private double lie(double x, double z) {
		double d = edge(x, z), g;
		if (inStore(x, z)) {
			g = floor + (noise(x / 5, z / 5, 5) + 1) * 0.8 * smooth(0.7, 0.95, d) + 4 * smooth(0.82, 1, d);
		} else {
			double hills = (noise(x / 16, z / 16, 4) + 1) * 1.3 * smooth(16, 26, Math.abs(z)) + (noise(x / 5, z / 5, 5) + 1) * 2 * smooth(0.75, 0.95, d);
			g = floor + hills + 9 * smooth(0.72, 1, d);
			// The hill the path comes down.
			g = Math.max(g, floor + (GALLERY - 0.5) * smooth(-28, 4, x) * (1 - smooth(16, 38, Math.abs(z))) + noise(x / 6, z / 6, 6) * smooth(-24, -10, x));
		}
		g = floor + (g - floor) * smooth(0, 6, -water(x, z)) * smooth(0, 5, -chocolate(x, z)) * smooth(0, 6, offFactory(x, z));
		Sample p = trail(x, z);
		if (p != null) {
			double off = Math.hypot(p.x - x, p.z - z);
			g = p.y - 1 + (g - (p.y - 1)) * smooth(2.4, 8, off);
		}
		return Math.max(g, floor);
	}

	/** How far outside the level floors this is (0: on one): the factory's, the hall's and the egg store's. */
	static double offFactory(double x, double z) {
		return Math.min(offBox(x, z, FACTORY_WEST, FACTORY_NORTH, FACTORY_EAST, FACTORY_SOUTH), Math.min(
				offBox(x, z, HALL_X - HALL_WIDE, FACTORY_SOUTH, HALL_X + HALL_WIDE, HALL_END), offBox(x, z, SHELVES_WEST, SHELVES_NORTH, SHELVES_EAST, SHELVES_SOUTH)));
	}

	private static double offBox(double x, double z, double west, double north, double east, double south) {
		return Math.hypot(Math.max(0, Math.max(west - x, x - east)), Math.max(0, Math.max(north - z, z - south)));
	}

	private static boolean hall(double x, double z) {
		return Math.abs(x - HALL_X) < HALL_WIDE && z >= FACTORY_SOUTH && z <= HALL_END;
	}

	/** Whether this block is inside one of the small caves, or the passage to it. */
	boolean inCave(int x, int y, int z) {
		for (Cave c : caves) {
			if (y > c.level && y < caveTop(c, x, z)) {
				return true;
			}
		}
		return false;
	}

	/** The first solid block over the cave here, or 0 if this isn't in it. */
	private int caveTop(Cave c, double x, double z) {
		double room = c.offMiddle(x, z) + noise(x / 3, z / 3, 32) * 0.5, passage = c.offPassage(x, z);
		int top = Integer.MIN_VALUE;
		if (room < c.r) {
			top = c.level + 1 + (int) Math.round(2.5 + (c.r * 0.95 - 1) * Math.sqrt(1 - room * room / (c.r * c.r)));
		}
		return passage < PASSAGE ? Math.max(top, c.level + (passage < 1 ? 4 : 3)) : top;
	}

	/** The cave this column is in and only in, outside the big caverns, or null. */
	public Cave cave(int x, int z) {
		for (Cave c : caves) {
			if (caveTop(c, x, z) > Integer.MIN_VALUE && (edge(x, z) >= 1 || c.fall > 0)) {
				return c;
			}
		}
		return null;
	}

	/** The sun: a ball hanging from the sky, over the far end of the factory so that it's in view as you arrive. */
	static final int SUN_X = -76, SUN_Z = -3, SUN_UP = HIGH - 7, SUN_R = 7;

	/** Whether this is part of the sun. */
	boolean sun(int x, int y, int z) {
		double dx = x - SUN_X, dy = y - (floor + SUN_UP), dz = z - SUN_Z;
		return dx * dx + dy * dy + dz * dz < (SUN_R + 0.3) * (SUN_R + 0.3);
	}

	/** What the roof is made of here. */
	enum Roof { ROCK, SKY, CLOUD, SUN }

	Roof roofing(int x, int z, double edge) {
		if (hall(x, z) && edge > 0.97) {
			return Math.abs(x - HALL_X) < 2 && Math.floorMod(z, 7) < 2 ? Roof.SUN : Roof.ROCK;
		} else if (inStore(x, z)) { // seams of sunstone in the rock
			return edge < 0.95 && Math.abs(noise(x / 9.0, z / 9.0, 33)) + noise(x / 3.0, z / 3.0, 34) * 0.15 < 0.13 ? Roof.SUN : Roof.ROCK;
		}
		double rough = noise(x / 6.0, z / 6.0, 23) + noise(x / 2.5, z / 2.5, 24) * 0.4;
		if (edge > 0.97 || rough < -0.2 - (0.97 - edge) * 4) {
			return Roof.ROCK; // the sky breaks up towards the walls
		}
		double cloud = noise(x / 13.0, z / 8.0, 25) + noise(x / 4.0, z / 4.0, 26) * 0.35;
		return cloud > 0.42 && Math.hypot(x - SUN_X, z - SUN_Z) > SUN_R + 4 ? Roof.CLOUD : Roof.SKY;
	}

	static final int POND_X = -70, POND_Z = 27, POOL_X = -22, POOL_Z = 30;

	/** How far inside the water's edge this is, in blocks (negative: outside). A pond under the waterfall, a stream, and a pool. */
	double water(double x, double z) {
		double pond = (1 - Math.hypot((x - POND_X) / 12, (z - POND_Z) / 8.5)) * 8.5;
		double pool = 5.5 - Math.hypot((x - POOL_X) * 0.8, z - POOL_Z);
		double stream = x > POND_X && x < POOL_X ? 1.8 - Math.abs(z - (28.5 + Math.sin(x / 7.0) * 2.5)) : -99;
		return Math.max(pond, Math.max(pool, stream));
	}

	/** The rock the waterfall comes over, from behind the pond to the wall. */
	static final int FALL_Z = 34, FALL_HIGH = 24;

	private boolean fallRock(double x, double z, double margin) {
		return Math.abs(x - POND_X) <= 6 + margin && z >= FALL_Z - margin && z < WIDE + 10;
	}

	/** Whether the waterfall's rock fills this block of the cavern. */
	boolean rock(int x, int y, int z) {
		if (!fallRock(x, z, noise(x / 4.0, y / 4.0 + z / 5.0, 7) * 2)) {
			return false;
		}
		boolean channel = Math.abs(x - POND_X) <= 1 && z == FALL_Z;
		return y <= floor + FALL_HIGH - (channel ? 1 : 0) + (z > FALL_Z || Math.abs(x - POND_X) > 1 ? 2 : 0);
	}

	/** The waterfall: 1 for a source at the top, 2 for the lip, 3 falling, or 0. */
	int fall(int x, int y, int z) {
		if (Math.abs(x - POND_X) > 1 || y > floor + FALL_HIGH || y <= floor) {
			return 0;
		}
		return z == FALL_Z && y == floor + FALL_HIGH ? 1 : z == FALL_Z - 1 ? (y == floor + FALL_HIGH ? 2 : 3) : 0;
	}

	/** The chocolate falls, at the east end of the egg store: the rock they come over, and how high. They pour to the west. */
	static final int POUR_X = -44, POUR_Z = 91, POUR_HIGH = 15;

	/** How far inside the chocolate's edge this is (negative: outside). A pool under the falls, a river the length of the store, and a pond. */
	double chocolate(double x, double z) {
		double pool = (1 - Math.hypot((x + 50) / 6.8, (z - POUR_Z) / 7)) * 6.8;
		double pond = 4.5 - Math.hypot(x + 101, (z - 100) * 1.1);
		double river = x > -101 && x < -48 ? 2.7 - Math.abs(z - river(x)) : -99;
		return Math.max(river, Math.max(pool, pond));
	}

	/** The middle of the chocolate river. */
	public static double river(double x) {
		return POUR_Z + 10 * smooth(-49, -62, x) + Math.sin(x / 7.0) * 1.5 * smooth(-56, -66, x);
	}

	private boolean pourRock(int x, int y, int z) {
		double rough = noise(z / 4.0, y / 4.0 + x / 5.0, 35) * 1.5;
		if (x < POUR_X || !inStore(x, z) || Math.abs(z - POUR_Z) > 6 + rough) {
			return false;
		}
		boolean channel = Math.abs(z - POUR_Z) <= 1 && x == POUR_X;
		return y <= floor + POUR_HIGH - (channel ? 1 : 0) + (x > POUR_X || Math.abs(z - POUR_Z) > 1 ? 2 : 0);
	}

	/** Whether the rock behind one of the falls fills this block. There may be a cave in each. */
	boolean cliff(int x, int y, int z) {
		return gate(x, y, z) > 0 || (rock(x, y, z) || pourRock(x, y, z) || shell(x, y, z)) && !inCave(x, y, z);
	}

	/** Rock right round the caves behind the falls, which would stick out at the sides. */
	private boolean shell(int x, int y, int z) {
		for (Cave c : caves) {
			if (c.fall == 0) {
				continue;
			}
			boolean behind = c.fall == 1 ? z > FALL_Z : x > POUR_X;
			double far = c.offMiddle(x, z), thick = c.r + 2.6 + noise(x / 3.0 + z / 3.0, y / 3.0, 37);
			if (behind && far < thick && y <= c.level + 4 + (c.r + 1) * Math.sqrt(1 - far * far / (thick * thick))) {
				return true;
			}
		}
		return false;
	}

	/** The chocolate falls, as {@link #fall}. */
	int pour(int x, int y, int z) {
		if (Math.abs(z - POUR_Z) > 1 || y > floor + POUR_HIGH || y <= floor) {
			return 0;
		}
		return x == POUR_X && y == floor + POUR_HIGH ? 1 : x == POUR_X - 1 ? (y == floor + POUR_HIGH ? 2 : 3) : 0;
	}

	/** Half the width of the egg this far above your feet, {@code more} blocks bigger all round than the opening; 0 above and below it. */
	private static double gateWidth(double up, double more) {
		double t = (up + GATE_LOW + more) / (GATE_HIGH + GATE_LOW + 2 * more), widest = 0.42;
		double off = t < widest ? (widest - t) / widest : (t - widest) / (1 - widest);
		return t <= 0 || t >= 1 ? 0 : (GATE_WIDE + more) * (t < widest ? Math.sqrt(1 - off * off) : Math.pow(1 - Math.pow(off, 1.8), 0.62)); // narrower at the top
	}

	/** Whether the arch goes through this column. */
	boolean inGate(int x, int z) {
		return x >= GATE && x < GATE + GATE_DEEP && Math.abs(z - gateZ) <= 5;
	}

	/** The rock face that the arch is in, bending back to the cavern's own wall on both sides. */
	private boolean behindGate(double x, double z) {
		double off = Math.abs(z - gateZ);
		return x >= GATE + 10 * smooth(9, 26, off) + noise(z / 4, 3, 42) * 1.6 * smooth(6, 10, off);
	}

	/** The arch's stonework: 1 for the ring round the opening, 2 for the wider one that stands out from the rock, 3 for rock, or 0. */
	int gate(int x, int y, int z) {
		int up = y - gateFeet, off = Math.abs(z - gateZ);
		if (x == GATE - 1) {
			return off >= gateWidth(up, 1) && off < gateWidth(up, 2.2) ? 2 : 0;
		}
		return !inGate(x, z) || off < gateWidth(up, 0) ? 0 : off < gateWidth(up, 1) ? 1 : 3;
	}

	/** Round the arch, 0 to 1. */
	double roundGate(int y, int z) {
		return Math.atan2(y - gateFeet - 4, z - gateZ) / (2 * Math.PI) + 0.5;
	}

	private static double lump(double a, double b, double c) {
		return a * a + b * b + c * c;
	}

	/** Measured in heights of the pillar: how far to the side of its middle, up from its foot, and to its front. */
	private static boolean rabbit(double side, double up, double front) {
		if (up < 0.5) { // a pillar, wider at the foot, and a little deeper than it's wide: he's sitting
			double r = up < 0.14 ? 0.128 : 0.066 + 0.062 * (0.5 + 0.5 * Math.cos(Math.min(1, (up - 0.14) / 0.28) * Math.PI)); // round below, narrow at the neck
			if (side * side + front * front * 0.85 < r * r) {
				return true;
			}
		}
		if (lump(side / 0.112, (up - 0.51) / 0.095, (front - 0.015) / 0.115) < 1 || lump(side / 0.055, (up - 0.48) / 0.045, (front - 0.115) / 0.05) < 1) { // head and muzzle
			return true;
		}
		if (up < 0.56) {
			return false;
		}
		// The ears hold up the roof: they part as they rise, and spread where they meet it.
		double t = (up - 0.56) / 0.44, spread = 0.03 * Math.pow(Math.max(0, t - 0.8) / 0.2, 2);
		double wide = 0.027 + 0.025 * Math.sin(Math.pow(t, 0.8) * Math.PI) + spread, deep = 0.034 + spread;
		return lump((side - 0.056 - 0.045 * t) / wide, front / deep, 0) < 1;
	}

	boolean pillar(int x, int y, int z) {
		for (Pillar p : pillars) {
			double dx = x - p.x, dz = z - p.z, h = p.high();
			if (Math.abs(dx) > h * 0.3 || Math.abs(dz) > h * 0.3) {
				continue;
			}
			double rough = 1 + 0.08 * noise(x / 3.0 + z / 5.0, y / 3.0 + z / 4.0, 41); // worn, not carved
			double side = Math.abs(dx * p.towardsZ - dz * p.towardsX) / h, front = (dx * p.towardsX + dz * p.towardsZ) / h;
			if (rabbit(side * rough, Math.min(1, Math.max(0, (y - p.foot) / h)), front * rough)) {
				return true;
			}
		}
		return false;
	}

	// ---- both

	/** The open spaces in this column, lowest first. */
	public List<Gap> column(int x, int z) {
		List<Gap> gaps = new ArrayList<>(2);
		List<Sample> around = around(x, z);
		Sample best = null;
		double least = 0, before = 0;
		for (Sample p : around) {
			if (p.s > arrives + 24) { // well inside
				break;
			}
			if (best != null && p.s - before > 14) {
				tube(gaps, best, Math.sqrt(least));
				best = null;
			}
			double d = (p.x - x) * (p.x - x) + (p.z - z) * (p.z - z);
			if (best == null || d < least) {
				best = p;
				least = d;
			}
			before = p.s;
		}
		if (best != null) {
			tube(gaps, best, Math.sqrt(least));
		}
		if (inGate(x, z)) {
			Sample p = trail(x, z);
			join(gaps, new Gap(2 * gateFeet, gateFeet + 13, true, p == null ? -1 : p.s, p == null ? 99 : Math.hypot(p.x - x, p.z - z)));
		} else if (edge(x, z) < 1 && !behindGate(x, z)) {
			int roof = (int) Math.round(roof(x, z));
			Sample p = trail(x, z);
			double off = p == null ? 99 : Math.hypot(p.x - x, p.z - z);
			int feet = off <= 2.4 ? (int) Math.round(p.y * 2) : 2 * ((int) Math.round(ground(x, z)) + 1);
			if (roof - feet / 2 >= 3) {
				join(gaps, new Gap(feet, roof, true, p == null ? -1 : p.s, off));
			}
		}
		if (hall(x, z)) {
			double off = (x - HALL_X) / (HALL_WIDE + 0.2);
			join(gaps, new Gap(2 * (floor + 1), floor + 5 + (int) Math.round(2.4 * Math.sqrt(1 - off * off) + noise(z / 5.0, x / 5.0, 36) * 0.6), true, -1, 99));
		}
		for (Cave c : caves) {
			int top = caveTop(c, x, z);
			if (top > Integer.MIN_VALUE) {
				join(gaps, new Gap(2 * (c.level + 1), top, true, -1, 99));
			}
		}
		gaps.sort((a, b) -> Integer.compare(a.feet, b.feet));
		return gaps;
	}

	/** Adds this to the open spaces in a column, as one with any that it meets. */
	private static void join(List<Gap> gaps, Gap gap) {
		for (int i = 0; i < gaps.size(); i++) {
			Gap other = gaps.get(i);
			if (other.top >= gap.bottom() && other.bottom() <= gap.top) {
				boolean trail = other.cavern && other.off < gap.off;
				gap = new Gap(Math.min(other.feet, gap.feet), Math.max(other.top, gap.top), true, trail ? other.s : gap.s, trail ? other.off : gap.off);
				gaps.remove(i--);
			}
		}
		gaps.add(gap);
	}

	private void tube(List<Gap> gaps, Sample p, double off) {
		double wide = 2.55 + noise(p.s / 9, 0, 9) * 0.45;
		if (off <= wide) {
			int feet = (int) Math.round(p.y * 2);
			double arch = 3.1 + 2.1 * Math.sqrt(1 - off * off / (wide * wide)) + noise(p.s / 6, 5, 10) * 0.4;
			gaps.add(new Gap(feet, (int) Math.round(p.y + arch), false, p.s, off));
		}
	}

	/** The top of the mound here, where the ground without it is this high. It runs out into the lie of the land. */
	public int mound(int x, int z, int ground) {
		double q = Math.pow(x / (double) (x > 0 ? MOUND_BACK : MOUND_FRONT), 2) + Math.pow(z / (double) MOUND_SIDE, 2);
		double top = surface + MOUND_HIGH + noise(x / 6.0, z / 6.0, 11);
		return q >= 1 || top <= ground ? ground : ground + (int) Math.round((top - ground) * (1 - q * q));
	}

	/** Whether this place has the Warren's own biome: the cavern and the path, and enough round them that nothing of the biomes outside spills in. */
	public boolean inBiome(int x, int y, int z) {
		if (y > floor - 14 && y < floor + HIGH + 14 && Math.abs(x - MIDDLE) < LONG + 14 && Math.abs(z) < WIDE + 14 && main(x, z) < 1.22) {
			return true;
		}
		if (y > floor - 14 && y < floor + STORE_HIGH + 14) {
			if (z > 40 && store(x, z) < 1.35 || Math.abs(x - HALL_X) < 16 && z > 0 && z < HALL_END) {
				return true;
			}
			for (Cave c : caves) {
				if (Math.min(c.offMiddle(x, z) - c.r, c.offPassage(x, z)) < 11) {
					return true;
				}
			}
		}
		if (y > surface - 16) {
			return false;
		}
		for (Sample p : around(x, z)) {
			if (p.s < arrives && y > p.y - 11 && y < p.y + 15) {
				return true;
			}
		}
		return false;
	}

	/** Where in the cavern the air itself gives light. */
	public boolean daylight(int x, int y, int z, Gap gap) {
		if (y == gap.bottom() + 1 && (Math.floorMod(x, 4) == 0 && Math.floorMod(z, 4) == 0 || Math.floorMod(x, 4) == 2 && Math.floorMod(z, 4) == 2)) {
			return true;
		}
		int layer = Math.floorDiv(y - floor, 6), shift = (layer & 1) * 3;
		return Math.floorMod(y - floor, 6) == 0 && Math.floorMod(x + shift, 6) == 0 && Math.floorMod(z + shift, 6) == 0 && y > gap.bottom();
	}

	static double smooth(double from, double to, double v) {
		double t = Math.min(1, Math.max(0, (v - from) / (to - from)));
		return t * t * (3 - 2 * t);
	}

	/** -1 to 1, changing gently. */
	double noise(double x, double z, int which) {
		int ix = (int) Math.floor(x), iz = (int) Math.floor(z);
		double fx = x - ix, fz = z - iz;
		fx = fx * fx * (3 - 2 * fx);
		fz = fz * fz * (3 - 2 * fz);
		double a = dice(ix, which, iz), b = dice(ix + 1, which, iz), c = dice(ix, which, iz + 1), d = dice(ix + 1, which, iz + 1);
		return (a + (b - a) * fx + (c - a) * fz + (a - b - c + d) * fx * fz) * 2 - 1;
	}

	/** 0 to 1, the same every time for the same block. */
	public double dice(int x, int y, int z) {
		long h = seed ^ x * 0x9E3779B97F4A7C15L ^ y * 0xC2B2AE3D27D4EB4FL ^ z * 0x165667B19E3779F9L;
		h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
		h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
		return ((h ^ (h >>> 31)) >>> 11) * 0x1.0p-53;
	}
}
