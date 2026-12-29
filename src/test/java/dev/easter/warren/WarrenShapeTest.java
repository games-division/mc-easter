// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.warren;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The Easter Bunny's home (DESIGN section 4): the way in can be walked, it's light, and it fits. */
class WarrenShapeTest {
	private static final int R = 135;
	private static final long[] SEEDS = {1, 77, -9000, 123456789L, 42424242L, Long.MIN_VALUE + 5};

	@BeforeAll
	static void start() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	/** Every open space in a Warren. */
	private static Map<Long, List<WarrenShape.Gap>> all(WarrenShape shape) {
		Map<Long, List<WarrenShape.Gap>> all = new HashMap<>();
		for (int x = -R; x <= R; x++) {
			for (int z = -R; z <= R; z++) {
				List<WarrenShape.Gap> gaps = shape.column(x, z);
				if (!gaps.isEmpty()) {
					all.put(key(x, z), gaps);
				}
			}
		}
		return all;
	}

	private static long key(int x, int z) {
		return (long) x << 32 | z & 0xFFFFFFFFL;
	}

	@Test
	void theWayDownCanBeWalkedWithoutJumping() {
		for (long seed : SEEDS) {
			WarrenShape shape = new WarrenShape(seed, 70, -30);
			Map<Long, List<WarrenShape.Gap>> all = all(shape);
			record At(int x, int z, WarrenShape.Gap gap) {}
			Map<Long, List<WarrenShape.Gap>> been = new HashMap<>();
			ArrayDeque<At> todo = new ArrayDeque<>();
			todo.add(new At(WarrenShape.DOOR, 0, shape.column(WarrenShape.DOOR, 0).getLast()));
			boolean end = false;
			while (!todo.isEmpty()) {
				At at = todo.poll();
				List<WarrenShape.Gap> seen = been.computeIfAbsent(key(at.x, at.z), k -> new ArrayList<>());
				if (seen.contains(at.gap)) {
					continue;
				}
				seen.add(at.gap);
				end |= at.gap.cavern() && at.gap.s() > shape.path.getLast().s() - 5;
				for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
					for (WarrenShape.Gap to : all.getOrDefault(key(at.x + d[0], at.z + d[1]), List.of())) {
						// On the path all the way, half a block at a time, and both ways.
						if (to.off() < 2 && Math.abs(to.feet() - at.gap.feet()) <= 1 && to.top() - to.feet() / 2.0 >= 2.5) {
							todo.add(new At(at.x + d[0], at.z + d[1], to));
						}
					}
				}
			}
			assertTrue(end, "seed " + seed);
		}
	}

	@Test
	void itFitsInAStructuresReachAndTheTurnsDontMeet() {
		for (long seed : SEEDS) {
			WarrenShape shape = new WarrenShape(seed, 100, -20);
			for (Map.Entry<Long, List<WarrenShape.Gap>> column : all(shape).entrySet()) {
				int x = (int) (column.getKey() >> 32), z = (int) (long) column.getKey();
				assertTrue(Math.abs(x) <= WarrenShape.REACH - 3 && Math.abs(z) <= WarrenShape.REACH - 3, "seed " + seed + " " + x + " " + z);
				List<WarrenShape.Gap> gaps = column.getValue();
				for (int i = 1; i < gaps.size(); i++) {
					assertTrue(gaps.get(i).ground() - gaps.get(i - 1).top() >= 4, "seed " + seed + " at " + x + " " + z + " " + gaps);
				}
				for (WarrenShape.Gap gap : gaps) {
					assertTrue(gap.top() <= shape.floor + WarrenShape.HIGH + 3 || !gap.cavern(), gap.toString());
				}
			}
		}
	}

	@Test
	void longAndWindingButGentle() {
		for (long seed : SEEDS) {
			WarrenShape shape = new WarrenShape(seed, 70, -30);
			assertTrue(shape.length() > 240 && shape.length() < 330, "length " + shape.length());
			assertTrue(new WarrenShape(seed, 100, -25).steepness() < 0.42);
			// Round to the left and the right, for a good few turns.
			int turns = 0;
			double was = 0, way = 0;
			for (int i = 24; i < shape.path.size() && shape.path.get(i).s() < shape.length(); i += 24) {
				WarrenShape.Sample a = shape.path.get(i - 24), b = shape.path.get(i);
				double now = Math.atan2(b.z() - a.z(), b.x() - a.x()), by = Math.IEEEremainder(now - way, 2 * Math.PI);
				if (by * was < 0) {
					turns++;
				}
				was = by;
				way = now;
			}
			assertTrue(turns >= 3, "turns " + turns);
		}
	}

	@Test
	void asBrightAsDayOnTheGround() {
		WarrenShape shape = new WarrenShape(5, 70, -30);
		Map<Long, List<WarrenShape.Gap>> all = all(shape);
		// The light spreads as the game's does: one less for every block, round the rock.
		Map<BlockPos, Integer> light = new HashMap<>();
		ArrayDeque<BlockPos> todo = new ArrayDeque<>();
		for (Map.Entry<Long, List<WarrenShape.Gap>> column : all.entrySet()) {
			int x = (int) (column.getKey() >> 32), z = (int) (long) column.getKey();
			for (WarrenShape.Gap gap : column.getValue()) {
				for (int y = gap.bottom(); gap.cavern() && y < Math.min(gap.top(), gap.bottom() + 12); y++) {
					if (open(shape, gap, x, y, z)) {
						BlockPos pos = new BlockPos(x, y, z);
						boolean source = shape.daylight(x, y, z, gap);
						light.put(pos, source ? 15 : 0);
						if (source) {
							todo.add(pos);
						}
					}
				}
			}
		}
		while (!todo.isEmpty()) {
			BlockPos pos = todo.poll();
			int next = light.get(pos) - 1;
			for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) {
				BlockPos to = pos.relative(d);
				if (light.getOrDefault(to, 99) < next) {
					light.put(to, next);
					todo.add(to);
				}
			}
		}
		int places = 0, bright = 0, dark = 0;
		for (Map.Entry<Long, List<WarrenShape.Gap>> column : all.entrySet()) {
			int x = (int) (column.getKey() >> 32), z = (int) (long) column.getKey();
			for (WarrenShape.Gap gap : column.getValue()) {
				if (gap.cavern() && shape.cave(x, z) == null && open(shape, gap, x, gap.bottom(), z)) {
					int here = light.get(new BlockPos(x, gap.bottom(), z));
					places++;
					bright += here >= 11 ? 1 : 0;
					dark += here == 0 ? 1 : 0;
				}
			}
		}
		assertTrue(bright > places * 0.95, bright + " of " + places);
		assertTrue(dark < 10, "only a nook or two under the stone rabbits is dark: " + dark);
	}

	private static boolean open(WarrenShape shape, WarrenShape.Gap gap, int x, int y, int z) {
		return !shape.pillar(x, y, z) && !shape.cliff(x, y, z);
	}

	/** From the factory floor, down the hall, to the shelves and every hidden cave, with no more than a jump (or a swim through a fall). */
	@Test
	void theStoreAndTheCavesCanBeReached() {
		for (long seed : SEEDS) {
			WarrenShape shape = new WarrenShape(seed, 70, -30);
			Map<Long, List<WarrenShape.Gap>> all = all(shape);
			Map<Long, Integer> been = new HashMap<>(); // and how high the ground is
			ArrayDeque<int[]> todo = new ArrayDeque<>();
			todo.add(new int[] {-60, 0});
			been.put(key(-60, 0), shape.floor);
			while (!todo.isEmpty()) {
				int[] at = todo.poll();
				int ground = been.get(key(at[0], at[1]));
				for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
					int x = at[0] + d[0], z = at[1] + d[1];
					for (WarrenShape.Gap gap : all.getOrDefault(key(x, z), List.of())) {
						int to = gap.ground();
						if (gap.cavern() && !been.containsKey(key(x, z)) && Math.abs(to - ground) <= 1 && open(shape, gap, x, to + 1, z) && open(shape, gap, x, to + 2, z)
								&& gap.top() > to + 2) {
							been.put(key(x, z), to);
							todo.add(new int[] {x, z});
						}
					}
				}
			}
			assertTrue(been.containsKey(key(-75, 82)), "the store, seed " + seed);
			assertTrue(shape.caves.size() >= 5, "seed " + seed + " " + shape.caves);
			for (WarrenShape.Cave cave : shape.caves) {
				assertTrue(been.containsKey(key(cave.x(), cave.z())), "seed " + seed + " " + cave);
				assertTrue(shape.cave(cave.x(), cave.z()) == cave, "hidden: " + cave);
			}
		}
	}

	/** Several caves in every Warren, never crowded, and not in the same places. */
	@Test
	void theCavesAreInDifferentPlaces() {
		java.util.Set<Integer> counts = new java.util.TreeSet<>();
		java.util.Set<Long> places = new java.util.HashSet<>();
		int all = 0, warrens = 150;
		for (long seed = 0; seed < warrens; seed++) {
			WarrenShape shape = new WarrenShape(seed * 7919 - 400, 70, -30);
			counts.add(shape.caves.size());
			for (WarrenShape.Cave cave : shape.caves) {
				assertTrue(Math.abs(cave.x()) + cave.r() < 122 && Math.abs(cave.z()) + cave.r() < 122, cave.toString());
				if (cave.fall() == 0) {
					all++;
					places.add(key(Math.floorDiv(cave.x(), 8), Math.floorDiv(cave.z(), 8)));
				}
			}
		}
		System.out.println("caves in a Warren: " + counts + ", on average " + (double) all / warrens + " in the walls; places: " + places.size());
		assertTrue(java.util.Collections.min(counts) >= 4, counts.toString());
		assertTrue(places.size() > 40, "places " + places.size());
	}

	/** Every stone rabbit stands on the ground, reaches the roof, and keeps clear of the factory, the shelves and the way through. */
	@Test
	void theRabbitsHoldUpTheRoof() {
		for (long seed : SEEDS) {
			WarrenShape shape = new WarrenShape(seed, 70, -30);
			assertTrue(shape.pillars.size() >= 8, "seed " + seed + " " + shape.pillars);
			for (WarrenShape.Pillar p : shape.pillars) {
				int blocks = 0;
				boolean roof = false;
				for (int x = (int) p.x() - 12; x <= p.x() + 12; x++) {
					for (int z = (int) p.z() - 12; z <= p.z() + 12; z++) {
						for (WarrenShape.Gap gap : shape.column(x, z)) {
							for (int y = gap.ground() + 1; gap.cavern() && y < gap.top(); y++) {
								if (shape.pillar(x, y, z)) {
									blocks++;
									roof |= y == gap.top() - 1;
									assertTrue(y > gap.ground() + 6 || !dev.easter.factory.FactoryPlan.PLAN.covers(x, z) && gap.off() > 2, "in the way at " + x + " " + z + " " + p);
								}
							}
						}
					}
				}
				assertTrue(roof && blocks > 60, "seed " + seed + " " + p + " blocks " + blocks);
			}
		}
	}

	@Test
	void waterStaysWhereItIs() {
		for (long seed : SEEDS) {
			WarrenShape shape = new WarrenShape(seed, 70, -30);
			for (int x = -125; x < 20; x++) {
				for (int z = -55; z < 121; z++) {
					if (shape.water(x, z) <= 0 && shape.chocolate(x, z) <= 0) {
						continue;
					}
					for (int[] d : new int[][] {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
						List<WarrenShape.Gap> gaps = shape.column(x + d[0], z + d[1]);
						assertTrue(gaps.isEmpty() || gaps.getFirst().ground() >= shape.floor, "a bank at " + x + " " + z);
					}
				}
			}
			assertEquals(1, shape.fall(WarrenShape.POND_X, shape.floor + WarrenShape.FALL_HIGH, WarrenShape.FALL_Z));
			assertTrue(shape.water(WarrenShape.POND_X, WarrenShape.FALL_Z - 1) > 0, "it falls into the pond");
			assertEquals(1, shape.pour(WarrenShape.POUR_X, shape.floor + WarrenShape.POUR_HIGH, WarrenShape.POUR_Z));
			assertTrue(shape.chocolate(WarrenShape.POUR_X - 1, WarrenShape.POUR_Z) > 0, "it pours into the pool");
			assertFalse(shape.rock(WarrenShape.POND_X, shape.floor + WarrenShape.FALL_HIGH, WarrenShape.FALL_Z));
		}
	}

	@Test
	void turningGoesThereAndBack() {
		BlockPos mound = new BlockPos(1000, 70, -333);
		for (int turn = 0; turn < 8; turn++) {
			BlockPos at = WarrenPiece.out(mound, turn, 17, -5);
			assertArrayEquals(new int[] {17, -5}, WarrenPiece.in(mound, turn, at.getX(), at.getZ()));
		}
	}

	@Test
	void theBiomeCoversAllOfItButNotTheMound() {
		WarrenShape shape = new WarrenShape(9, 70, -30);
		for (Map.Entry<Long, List<WarrenShape.Gap>> column : all(shape).entrySet()) {
			int x = (int) (column.getKey() >> 32), z = (int) (long) column.getKey();
			for (WarrenShape.Gap gap : column.getValue()) {
				if (gap.top() < shape.surface - 17) {
					assertTrue(shape.inBiome(x, gap.bottom(), z) && shape.inBiome(x, gap.top(), z), x + " " + z + " " + gap);
				}
			}
		}
		assertFalse(shape.inBiome(0, 72, 0));
	}

	/** The way in is an arch the shape of an egg, always whole, with the path through it and the cavern open in front. */
	@Test
	void theWayInIsAnEgg() {
		for (long seed : SEEDS) {
			WarrenShape shape = new WarrenShape(seed, 70, -30);
			int x = WarrenShape.GATE, feet = shape.gateFeet, z = shape.gateZ;
			int[] wide = new int[11];
			for (int up = 0; up < 11; up++) {
				for (int dz = -5; dz <= 5; dz++) {
					wide[up] += shape.gate(x, feet + up, z + dz) == 0 ? 1 : 0;
				}
			}
			assertTrue(wide[4] == 9 && wide[0] >= 5 && wide[0] < 9 && wide[10] <= 3 && wide[7] > wide[10], "seed " + seed + " " + java.util.Arrays.toString(wide));
			for (int dz = -6; dz <= 6; dz++) { // room for all of it to be seen
				int at = z + dz;
				int ring = java.util.stream.IntStream.range(0, 15).filter(up -> shape.gate(x - 1, feet + up, at) > 0).max().orElse(0);
				assertTrue(shape.column(x - 1, at).stream().anyMatch(g -> g.cavern() && g.ground() <= feet && g.top() > feet + ring), "seed " + seed + " " + dz + " " + shape.column(x - 1, at));
			}
			for (WarrenShape.Sample p : shape.path) {
				if (p.s() > shape.arrives - 10 && p.x() >= x - 1 && p.x() <= x + WarrenShape.GATE_DEEP) {
					assertTrue(Math.abs(p.z() - z) < 1.2 && p.y() == feet, "seed " + seed + " " + p + " " + z);
				}
			}
		}
	}
}
