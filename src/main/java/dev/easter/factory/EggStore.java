// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.factory;

import dev.easter.registry.ModBlocks;
import dev.easter.warren.WarrenShape;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

/** Where the baskets go: mossy stone shelves of eggs waiting to be delivered, and a bridge over the chocolate river. */
final class EggStore {
	private EggStore() {}

	/** The line runs down the hall to this z, then east to stop short of this x. */
	static final int LINE = 82, END = -57;
	/** The gap through the middle of the shelves, and the bridge that it leads to. */
	private static final int AISLE = -78;
	/** Shelves with their backs together: middle, west and east ends. */
	private static final int[][] SHELVES = {{76, -92, -61}, {88, -94, -62}, {94, -92, -65}};

	static void build(FactoryPlan plan) {
		for (int[] row : SHELVES) {
			shelf(plan, row[0], row[1], AISLE - 2);
			shelf(plan, row[0], AISLE + 2, row[2]);
		}
		// The end of the line: under a stone arch and into the barrels.
		for (int x = END - 3; x <= END; x++) {
			for (int dz = -1; dz <= 1; dz++) {
				for (int y = 1; y <= 3; y++) {
					if (x == END) {
						plan.set(x, y, LINE + dz, Blocks.BARREL);
					} else if (dz != 0 && x != END - 2) {
						plan.set(x, y, LINE + dz, stone(x, y, dz));
					}
				}
				plan.set(x, 4, LINE + dz, dz == 0 ? stone(x, 4, dz) : Blocks.MOSSY_STONE_BRICK_SLAB);
			}
		}
		plan.posts.add(new FactoryPlan.Post(END - 5, 1, LINE - 1, Direction.SOUTH, WorkerRabbit.Job.PACK));
		plan.posts.add(new FactoryPlan.Post(END - 6, 1, LINE + 1, Direction.NORTH, WorkerRabbit.Job.PACK));
		plan.posts.add(new FactoryPlan.Post(-70, 1, 79, Direction.NORTH, WorkerRabbit.Job.CARRY));
		plan.posts.add(new FactoryPlan.Post(-86, 1, 85, Direction.SOUTH, WorkerRabbit.Job.CARRY));
		plan.posts.add(new FactoryPlan.Post(-71, 1, 91, Direction.NORTH, WorkerRabbit.Job.CARRY));
		plan.posts.add(new FactoryPlan.Post(-94, 1, 77, Direction.EAST, WorkerRabbit.Job.CHECK));
		bridge(plan);
	}

	private static Block stone(int x, int y, int z) {
		return switch (Math.floorMod(x * 7 + y * 5 + z * 11 + x * z, 8)) {
			case 0, 1, 2 -> Blocks.MOSSY_COBBLESTONE;
			case 3 -> Blocks.STONE_BRICKS;
			case 4 -> Blocks.MOSS_BLOCK;
			default -> Blocks.MOSSY_STONE_BRICKS;
		};
	}

	/** Three shelves high on both sides of a stone wall. */
	private static void shelf(FactoryPlan plan, int middle, int west, int east) {
		BlockState board = Blocks.MOSSY_STONE_BRICK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
		for (int x = west; x <= east; x++) {
			boolean upright = x == west || x == east || (x - west) % 5 == 0 && east - x > 2;
			for (int side = -1; side <= 1; side++) {
				int z = middle + side;
				for (int y = 1; y <= 6; y++) {
					if (side == 0 || upright || y == 1) {
						plan.set(x, y, z, stone(x, y, z));
					} else if (y == 3 || y == 5) {
						plan.set(x, y, z, board);
					} else if (Math.floorMod(x * 13 + y * 7 + z * 3, 11) != 0) {
						plan.set(x, y, z, ModBlocks.EGG_HEAP);
					}
				}
				int pick = Math.floorMod(x * 5 + z * 3, 7);
				if (side == 0 && upright && (x - west) % 10 == 0) {
					plan.set(x, 7, z, Blocks.LANTERN);
				} else if ((side == 0 || upright) && pick < 4) {
					plan.set(x, 7, z, Blocks.MOSS_CARPET);
				} else if (side == 0 && pick == 5) {
					plan.set(x, 7, z, ModBlocks.EGG_HEAP);
				}
			}
		}
	}

	/** Up, over and down in half steps, with walls to stop you falling in. */
	private static void bridge(FactoryPlan plan) {
		int middle = (int) Math.round(WarrenShape.river(AISLE));
		for (int dz = -5; dz <= 5; dz++) {
			int z = middle + dz, off = Math.abs(dz);
			for (int dx = -2; dx <= 2; dx++) {
				int x = AISLE + dx;
				boolean rail = Math.abs(dx) == 2;
				if (off == 5) {
					if (!rail) {
						plan.set(x, 1, z, Blocks.MOSSY_STONE_BRICK_SLAB);
					}
					continue;
				}
				if (off >= 3) {
					plan.set(x, 1, z, stone(x, 1, z));
				}
				if (off <= 3) {
					plan.set(x, 2, z, Blocks.MOSSY_STONE_BRICK_SLAB);
				}
				if (rail) {
					plan.set(x, off <= 3 ? 3 : 2, z, Blocks.MOSSY_STONE_BRICK_WALL);
				}
			}
		}
	}
}
