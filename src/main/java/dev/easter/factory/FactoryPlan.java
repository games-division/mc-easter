// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.factory;

import dev.easter.registry.ModBlocks;
import dev.easter.warren.WarrenShape;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * The egg factory, block by block, in the Warren's own coordinates (x and z from the mound, y from the cavern's floor).
 * One line, followed from east to west: cocoa grove, three vats, press, cooling tunnel, painters, foil, packers, and
 * off down the hall to the {@link EggStore}.
 */
public final class FactoryPlan {
	public static final FactoryPlan PLAN = new FactoryPlan();

	/** @param along how far along the line; @param load what comes onto it; @param after what leaves it */
	public record Cell(BlockState state, int along, int load, int after) {}

	public record Post(int x, int y, int z, Direction facing, WorkerRabbit.Job job) {}

	public final Map<BlockPos, Cell> cells = new LinkedHashMap<>();
	public final List<Post> posts = new ArrayList<>();
	public final List<int[]> cows = List.of(new int[] {-36, -4}, new int[] {-33, -3});
	public final BlockPos hopper = new BlockPos(-41, 1, -9), chute = new BlockPos(-90, 1, 8);
	/** Signs, and what they say (four lines of the language file: this and .1 to .4). */
	public final Map<BlockPos, String> signs = Map.of(new BlockPos(-40, 1, -9), "sign.easter.hopper", new BlockPos(-90, 1, 7), "sign.easter.chute",
			new BlockPos(-57, 1, 11), "sign.easter.bunny", new BlockPos(-93, 1, 79), "sign.easter.store");
	/** Where the Easter Bunny is to be found: by his garden path. */
	public final BlockPos bunny = new BlockPos(-59, 1, 12);
	/** How many belts there are, one after another. */
	public final int length;
	/** How far along the line the basket is that players collect their eggs from. */
	public final int collect;
	private final Set<Long> floor = new HashSet<>();
	private final Map<Long, Integer> belts = new LinkedHashMap<>();
	private int along;
	private int x = -50, z = 13, load = EggLine.TRAY;

	private FactoryPlan() {
		// The line. Each stretch is laid before what stands over it.
		belt(Direction.NORTH, 4, EggLine.MILK); // z 13 to 9: under the milk chocolate
		belt(Direction.NORTH, 7, EggLine.DARK);
		belt(Direction.NORTH, 7, EggLine.WHITE);
		belt(Direction.NORTH, 2, 0);
		belt(Direction.WEST, 7, EggLine.EGG); // the press, at x -57
		belt(Direction.WEST, 11, 0);
		belt(Direction.SOUTH, 4, EggLine.BANDS); // painters
		belt(Direction.SOUTH, 4, EggLine.PAINTED);
		belt(Direction.SOUTH, 5, EggLine.FOIL); // the wrapper, at z 6
		belt(Direction.SOUTH, 4, 0);
		belt(Direction.WEST, 11, EggLine.BASKET); // the packing shed, at x -79
		belt(Direction.WEST, 18, 0);
		collect = belts.get(key(chute.getX(), 10));
		belt(Direction.SOUTH, EggStore.LINE - 10, 0); // down the hall
		belt(Direction.EAST, EggStore.END - WarrenShape.HALL_X, 0);
		length = along;

		vat(9, ModBlocks.MILK_CHOCOLATE, ModBlocks.MILK_CHOCOLATE_STREAM);
		vat(2, ModBlocks.DARK_CHOCOLATE, ModBlocks.DARK_CHOCOLATE_STREAM);
		vat(-5, ModBlocks.WHITE_CHOCOLATE, ModBlocks.WHITE_CHOCOLATE_STREAM);
		catwalk();
		machine(-57, -7, true, Blocks.CONCRETE.pink(), ModBlocks.EGG_PRESS);
		cooling();
		painters();
		machine(-68, 6, false, Blocks.CONCRETE.yellow(), ModBlocks.FOIL_WRAPPER);
		packing();
		EggStore.build(this);
		grove();
		farmyard();
		set(hopper, ModBlocks.INGREDIENT_HOPPER.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
		set(chute, ModBlocks.EGG_CHUTE.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.EAST));
		signs.keySet().forEach(at -> set(at, Blocks.CHERRY_SIGN.defaultBlockState().setValue(BlockStateProperties.ROTATION_16, at.getZ() > 50 || at.getX() > -50 ? 8 : at.getX() > -60 ? 0 : 12)));
		posts.add(new Post(-43, 1, -9, Direction.NORTH, WorkerRabbit.Job.CHECK));
		for (int[] at : new int[][] {{-73, 4}, {-76, -1}, {-82, 5}, {-55, 13}}) {
			posts.add(new Post(at[0], 1, at[1], Direction.EAST, WorkerRabbit.Job.CARRY));
		}
		headquarters();
		garden();
		deck();
	}

	/** Whether the factory stands here, so that nothing grows. */
	public boolean covers(int x, int z) {
		return floor.contains(key(x, z));
	}

	private static long key(int x, int z) {
		return BlockPos.asLong(x, 0, z);
	}

	void set(BlockPos at, BlockState state) {
		cells.put(at, new Cell(state, 0, 0, 0));
		floor.add(key(at.getX(), at.getZ()));
	}

	void set(int x, int y, int z, BlockState state) {
		set(new BlockPos(x, y, z), state);
	}

	void set(int x, int y, int z, Block block) {
		set(x, y, z, block.defaultBlockState());
	}

	/** Lays {@code n} belts one way. In the middle of the one after them, what's on the belt becomes {@code then} (0: no change). */
	private void belt(Direction way, int n, int then) {
		for (int i = 0; i < n; i++) {
			BlockPos at = new BlockPos(x, 1, z);
			int after = changing == 0 ? load : changing;
			cells.put(at, new Cell(ModBlocks.CONVEYOR.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, way), along, load, after));
			floor.add(key(x, z));
			belts.put(key(x, z), along);
			load = after;
			changing = 0;
			along++;
			x += way.getStepX();
			z += way.getStepZ();
		}
		changing = then;
	}

	private int changing;

	/** A round copper vat on a brick stove, with a paddle, and a spout over the line. */
	private void vat(int cz, Block chocolate, Block stream) {
		int cx = -45;
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				int far = Math.max(Math.abs(dx), Math.abs(dz));
				if (Math.abs(dx) + Math.abs(dz) == 4) {
					continue;
				}
				set(cx + dx, 1, cz + dz, Blocks.BRICKS);
				set(cx + dx, 2, cz + dz, Blocks.COPPER_BLOCK.waxed().unaffected());
				set(cx + dx, 3, cz + dz, Blocks.CUT_COPPER.waxed().unaffected());
				set(cx + dx, 4, cz + dz, far == 2 ? Blocks.COPPER_BLOCK.waxed().unaffected() : chocolate);
			}
		}
		for (Direction side : Direction.Plane.HORIZONTAL) {
			set(cx + side.getStepX() * 2, 1, cz + side.getStepZ() * 2, Blocks.BLAST_FURNACE.defaultBlockState()
					.setValue(BlockStateProperties.HORIZONTAL_FACING, side).setValue(BlockStateProperties.LIT, true));
		}
		for (int side : new int[] {-2, 2}) {
			for (int y = 5; y <= 7; y++) {
				set(cx, y, cz + side, Blocks.CHERRY_FENCE);
			}
		}
		for (int dz = -2; dz <= 2; dz++) {
			set(cx, 8, cz + dz, Blocks.STRIPPED_CHERRY_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
		}
		set(cx, 7, cz, ModBlocks.PADDLE);
		// Low over the line; the nozzle under the end of it is drawn with the chocolate (FactoryRenderer).
		set(-48, 3, cz, Blocks.CUT_COPPER_SLAB.waxed().unaffected());
		set(-49, 3, cz, Blocks.CUT_COPPER_SLAB.waxed().unaffected());
		set(-50, 3, cz, Blocks.COPPER_BLOCK.waxed().unaffected());
		set(-50, 2, cz, stream);
	}

	/** A walk along the back of the vats, high enough to look into them, with stairs at the south end. */
	private void catwalk() {
		for (int z = -8; z <= 12; z++) {
			for (int x = -42; x <= -40; x++) {
				set(x, 3, z, Blocks.CHERRY_PLANKS);
			}
			set(-40, 4, z, Blocks.CHERRY_FENCE);
			if (Math.floorMod(z, 5) == 2) {
				set(-40, 1, z, Blocks.CHERRY_FENCE);
				set(-40, 2, z, Blocks.CHERRY_FENCE);
				set(-40, 5, z, ModBlocks.SUNSTONE);
			}
		}
		set(-41, 4, -8, Blocks.CHERRY_FENCE);
		set(-42, 4, -8, Blocks.CHERRY_FENCE);
		for (int step = 0; step < 3; step++) {
			for (int x = -42; x <= -40; x++) {
				set(x, 3 - step, 13 + step, Blocks.CHERRY_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
			}
		}
		for (int cz : new int[] {9, 2, -5}) {
			posts.add(new Post(-42, 4, cz, Direction.WEST, WorkerRabbit.Job.TIP));
		}
	}

	/** A machine over the line: open at both ends, with windows, and its works hanging from the roof. */
	private void machine(int cx, int cz, boolean alongX, Block body, Block works) {
		for (int l = -2; l <= 2; l++) {
			for (int s = -1; s <= 1; s++) {
				boolean corner = Math.abs(l) == 2;
				int x = cx + (alongX ? l : s), z = cz + (alongX ? s : l);
				if (s != 0) {
					for (int y = 1; y <= 3; y++) {
						set(x, y, z, corner ? body : Blocks.GLASS);
					}
				}
				set(x, 4, z, Math.floorMod(l, 2) == 0 ? body : Blocks.CONCRETE.white());
			}
		}
		set(cx, 5, cz, Blocks.COPPER_BLOCK.waxed().unaffected());
		set(cx, 6, cz, Blocks.COPPER_GRATE.waxed().unaffected());
		cells.put(new BlockPos(cx, 3, cz), new Cell(works.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, alongX ? Direction.Axis.X : Direction.Axis.Z),
				belts.get(key(cx, cz)), 0, 0));
	}

	/** Cold blue glass over the line, with ice at each end. */
	private void cooling() {
		for (int x = -65; x <= -60; x++) {
			boolean end = x == -65 || x == -60;
			for (int z : new int[] {-8, -6}) {
				set(x, 1, z, end ? Blocks.PACKED_ICE : Blocks.STAINED_GLASS.lightBlue());
				set(x, 2, z, end ? Blocks.PACKED_ICE : Blocks.STAINED_GLASS.lightBlue());
			}
			for (int z = -8; z <= -6; z++) {
				set(x, 3, z, end ? Blocks.PACKED_ICE : Blocks.BLUE_ICE);
				if (!end || z == -7) {
					set(x, 4, z, Blocks.SNOW);
				}
			}
		}
	}

	/** Rabbits down both sides of the line, each with a table of paints across from it. */
	private void painters() {
		Block[] paints = {Blocks.DYED_CANDLE.pink(), Blocks.DYED_CANDLE.yellow(), Blocks.DYED_CANDLE.lightBlue(), Blocks.DYED_CANDLE.lime()};
		for (int i = 0; i < 4; i++) {
			int z = -5 + i * 2, side = i % 2 == 0 ? 1 : -1;
			posts.add(new Post(-68 + side, 1, z, side > 0 ? Direction.WEST : Direction.EAST, WorkerRabbit.Job.PAINT));
			set(-68 - side, 1, z, Blocks.CHERRY_PLANKS);
			set(-68 - side, 2, z, paints[i].defaultBlockState().setValue(CandleBlock.CANDLES, 4));
		}
	}

	private void packing() {
		for (int x : new int[] {-72, -74, -76}) {
			posts.add(new Post(x, 1, 11, Direction.NORTH, WorkerRabbit.Job.PACK));
		}
		posts.add(new Post(-73, 1, 9, Direction.SOUTH, WorkerRabbit.Job.PACK));
		posts.add(new Post(-75, 1, 9, Direction.SOUTH, WorkerRabbit.Job.PACK));
		machine(-79, 10, true, Blocks.CONCRETE.lightBlue(), ModBlocks.EGG_PRESS);
		int[][] stacks = {{-72, 2, 0}, {-73, 1, 1}, {-75, 2, 1}, {-76, 1, 0}, {-83, 1, 1}, {-84, 2, 0}};
		for (int[] s : stacks) {
			for (int y = 1; y <= s[1]; y++) {
				set(s[0], y, 14, s[2] == 0 ? Blocks.HAY_BLOCK : Blocks.BARREL);
			}
		}
	}

	private void grove() {
		int[][] trees = {{-36, 5, 4}, {-33, 9, 5}, {-37, 12, 4}, {-33, 3, 4}, {-34, 15, 4}};
		for (int[] t : trees) {
			int crown = t[2] + 1;
			for (int dx = -3; dx <= 3; dx++) {
				for (int dz = -3; dz <= 3; dz++) {
					for (int dy = -1; dy <= 2; dy++) {
						if (dx * dx + dz * dz + dy * dy * 2.5 < 6.8) {
							cells.putIfAbsent(new BlockPos(t[0] + dx, crown + dy, t[1] + dz),
									new Cell(Blocks.JUNGLE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true), 0, 0, 0));
						}
					}
				}
			}
			for (int y = 1; y <= crown; y++) {
				set(t[0], y, t[1], Blocks.JUNGLE_LOG);
			}
			int k = t[0] + t[1];
			for (Direction side : Direction.Plane.HORIZONTAL) {
				int y = 3 + Math.floorMod(k++, 2); // over the pickers' heads
				set(t[0] + side.getStepX(), y, t[1] + side.getStepZ(), Blocks.COCOA.defaultBlockState()
						.setValue(CocoaBlock.FACING, side.getOpposite()).setValue(CocoaBlock.AGE, k % 3 == 0 ? 1 : 2));
			}
		}
		posts.add(new Post(-35, 1, 5, Direction.WEST, WorkerRabbit.Job.PICK));
		posts.add(new Post(-33, 1, 10, Direction.NORTH, WorkerRabbit.Job.PICK));
		posts.add(new Post(-36, 1, 12, Direction.WEST, WorkerRabbit.Job.PICK));
	}

	/** Two cows for the milk. */
	private void farmyard() {
		for (int x = -38; x <= -31; x++) {
			for (int z = -6; z <= -1; z++) {
				floor.add(key(x, z));
				if (x == -38 || x == -31 || z == -6 || z == -1) {
					set(x, 1, z, x == -35 && z == -6 ? Blocks.CHERRY_FENCE_GATE.defaultBlockState() : Blocks.CHERRY_FENCE.defaultBlockState());
				}
			}
		}
		set(-32, 1, -2, Blocks.HAY_BLOCK);
	}

	/** The middle of the Bunny's headquarters: a great painted egg standing on the lawn, in the crook of the line. He lives downstairs and works upstairs. */
	private static final int HOUSE_X = -59, HOUSE_Z = 3, HOUSE_HIGH = 16, UPSTAIRS = 6;
	private static final double HOUSE_WIDE = 6.3;
	/** Where he stands to draw, and what he looks at. */
	public final BlockPos studio = new BlockPos(HOUSE_X, UPSTAIRS + 1, HOUSE_Z + 3), desk = studio.south();
	/** His reading stand. */
	public final BlockPos lectern = new BlockPos(HOUSE_X - 3, UPSTAIRS + 1, HOUSE_Z + 3);

	/** Whether this is inside the egg's outline. */
	private static boolean egg(int dx, int y, int dz) {
		double t = (y + 1.5) / (HOUSE_HIGH + 1.5), widest = 0.42, off = t < widest ? (widest - t) / widest : (t - widest) / (1 - widest);
		return y >= 0 && t < 1 && Math.hypot(dx, dz) <= HOUSE_WIDE * Math.sqrt(1 - off * off) + 0.15;
	}

	private static boolean indoors(int dx, int y, int dz) {
		return y > 0 && egg(dx, y, dz) && egg(dx + 1, y, dz) && egg(dx - 1, y, dz) && egg(dx, y, dz + 1) && egg(dx, y, dz - 1) && egg(dx, y + 1, dz);
	}

	/** Something in the house, measured from its middle. */
	private void house(int dx, int y, int dz, BlockState state) {
		set(HOUSE_X + dx, y, HOUSE_Z + dz, state);
	}

	private void house(int dx, int y, int dz, Block block) {
		house(dx, y, dz, block.defaultBlockState());
	}

	private void headquarters() {
		for (int y = 0; y <= HOUSE_HIGH; y++) {
			for (int dx = -7; dx <= 7; dx++) {
				for (int dz = -7; dz <= 7; dz++) {
					if (!egg(dx, y, dz)) {
						continue;
					}
					if (y == 0) {
						house(dx, 0, dz, Blocks.CHERRY_PLANKS);
						continue;
					}
					if (indoors(dx, y, dz)) {
						continue;
					}
					int off = Math.min(Math.abs(dx), Math.abs(dz)), far = Math.max(Math.abs(dx), Math.abs(dz));
					boolean window = far > 4 && (off <= 1 && (y == 3 || y == 4) || off <= 1 && y >= 8 && y <= 10);
					// White, with a zigzag round its middle and at the top, and plain bands between.
					int zig = Math.floorMod((int) Math.floor((Math.atan2(dz, dx) + Math.PI) / (2 * Math.PI) * 28), 2);
					Block shell = y == 2 ? Blocks.CONCRETE.yellow() : y == 5 + zig ? Blocks.CONCRETE.pink() : y == 7 ? Blocks.CONCRETE.lightBlue()
							: y == 11 ? Blocks.CONCRETE.lime() : y == 12 + zig ? Blocks.CONCRETE.yellow() : y == 15 ? Blocks.CONCRETE.pink() : Blocks.CONCRETE.white();
					house(dx, y, dz, window ? Blocks.GLASS : shell);
				}
			}
		}
		// The porch and door, on the south side.
		for (int dx = -1; dx <= 1; dx++) {
			for (int y = 1; y <= 3; y++) {
				house(dx, y, 5, Blocks.STRIPPED_CHERRY_WOOD);
			}
		}
		for (int y = 1; y <= 2; y++) {
			cells.remove(new BlockPos(HOUSE_X, y, HOUSE_Z + 4));
			house(0, y, 5, Blocks.CHERRY_DOOR.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
					.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, y == 1 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER));
			if (egg(0, y, 6)) { // the shell bulges out over the step
				cells.remove(new BlockPos(HOUSE_X, y, HOUSE_Z + 6));
			}
		}
		house(0, 0, 5, Blocks.CHERRY_PLANKS);
		home();
		stairs();
		studio();
	}

	/** Downstairs. */
	private void home() {
		rug(1, 0, DyeColor.PINK, DyeColor.WHITE);
		BlockState bed = Blocks.BED.pink().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
		house(-3, 1, 0, bed.setValue(BlockStateProperties.BED_PART, BedPart.FOOT));
		house(-3, 1, -1, bed.setValue(BlockStateProperties.BED_PART, BedPart.HEAD));
		house(-1, 1, -3, Blocks.BOOKSHELF);
		house(0, 1, -3, Blocks.BOOKSHELF);
		house(1, 1, -3, Blocks.BARREL);
		house(0, 2, -3, Blocks.POTTED_PINK_TULIP);
		house(1, 2, -3, Blocks.LANTERN);
		house(-2, 1, 2, Blocks.CRAFTING_TABLE);
		house(-3, 1, 2, Blocks.BARREL);
		house(-3, 2, 2, ModBlocks.EASTER_BASKET);
	}

	private void rug(int y, int middle, DyeColor one, DyeColor other) {
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				house(dx, y, middle + dz, Blocks.CARPET.pick((dx + dz) % 2 == 0 ? one : other));
			}
		}
	}

	/**
	 * Up the east side to a landing in the corner, then west along the back and out into the middle of the studio, two
	 * wide all the way. Books under the first flight, and the floor of the room above.
	 */
	private void stairs() {
		for (int dx = -6; dx <= 6; dx++) {
			for (int dz = -6; dz <= 6; dz++) {
				boolean well = dx >= 0 && (dz == -2 || dz == -3);
				if (indoors(dx, UPSTAIRS, dz) && !well) {
					house(dx, UPSTAIRS, dz, Blocks.CHERRY_PLANKS);
				}
			}
		}
		BlockState step = Blocks.CHERRY_STAIRS.defaultBlockState();
		for (int dx = 3; dx <= 6; dx++) {
			for (int dz = -3; dz <= 1; dz++) {
				int y = Math.min(3, 2 - dz);
				for (int under = 1; under < y; under++) {
					if (indoors(dx, under, dz)) {
						house(dx, under, dz, Blocks.BOOKSHELF);
					}
				}
				if (indoors(dx, y, dz)) {
					house(dx, y, dz, dz >= -1 ? step.setValue(StairBlock.FACING, Direction.NORTH) : Blocks.CHERRY_PLANKS.defaultBlockState());
				}
			}
		}
		house(2, 1, 1, Blocks.CHERRY_SLAB); // so you can get on from the room as well
		for (int up = 0; up < 3; up++) {
			for (int dz = -3; dz <= -2; dz++) {
				house(2 - up, 4 + up, dz, step.setValue(StairBlock.FACING, Direction.WEST));
			}
		}
		// Rails: beside the second flight, and round the stairwell upstairs.
		house(2, 5, -1, Blocks.CHERRY_FENCE);
		house(2, 4, -1, Blocks.CHERRY_FENCE);
		for (int dx = 0; dx <= 6; dx++) {
			if (indoors(dx, UPSTAIRS + 1, -1)) {
				house(dx, UPSTAIRS + 1, -1, Blocks.CHERRY_FENCE);
			}
		}
	}

	/** Upstairs, where he thinks up next year's eggs: a desk at the window, paints, a reading stand, books, and drawings on the walls. */
	private void studio() {
		int y = UPSTAIRS + 1;
		rug(y, 1, DyeColor.YELLOW, DyeColor.WHITE);
		// The desk, two deep, with paper where he works.
		BlockState top = Blocks.CHERRY_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
		for (int dx = -2; dx <= 2; dx++) {
			house(dx, y, 4, Math.abs(dx) == 2 ? Blocks.STRIPPED_CHERRY_WOOD.defaultBlockState() : top);
			if (Math.abs(dx) < 2) {
				house(dx, y, 5, top);
			}
		}
		house(0, y + 1, 4, Blocks.CARPET.white());
		house(1, y + 1, 4, ModBlocks.PAINT_JARS);
		house(2, y + 1, 4, ModBlocks.PAINTED_EGG);
		house(-2, y + 1, 4, Blocks.LANTERN);
		house(-1, y + 1, 5, ModBlocks.PAINTED_EGG);
		house(1, y + 1, 5, ModBlocks.PAINT_JARS);
		set(lectern, Blocks.LECTERN.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH).setValue(BlockStateProperties.HAS_BOOK, true));
		// Finished ones along the west window.
		for (int dz = -1; dz <= 1; dz++) {
			house(-5, y, dz, Blocks.CHERRY_PLANKS);
			house(-5, y + 1, dz, ModBlocks.PAINTED_EGG);
		}
		// Books right across the back, and his other tables.
		for (int dx = -3; dx <= 4; dx++) {
			int dz = -4; // beside the stairs, so there's no way to fall in from there
			for (int up = 0; up < 2; up++) {
				if (indoors(dx, y + up, dz - 1)) {
					house(dx, y + up, dz - 1, Blocks.CHERRY_PLANKS);
				}
			}
			if (indoors(dx, y + 1, dz)) {
				house(dx, y, dz, dx == 0 ? Blocks.CHISELED_BOOKSHELF.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH) : Blocks.BOOKSHELF.defaultBlockState());
				house(dx, y + 1, dz, dx == -2 ? ModBlocks.PAINT_JARS : dx == 2 ? ModBlocks.PAINTED_EGG : Blocks.BOOKSHELF);
			}
		}
		house(-4, y, -3, Blocks.LOOM.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
		house(-4, y, 2, Blocks.CARTOGRAPHY_TABLE);
		house(4, y, 3, Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON, 3)); // for his brushes
		house(3, y, 3, Blocks.BARREL);
		house(3, y + 1, 3, ModBlocks.PAINT_JARS);
		// Drawings, wherever there's a flat bit of wall.
		for (int dx = -6; dx <= 6; dx++) {
			for (int dz = -6; dz <= 6; dz++) {
				if (!indoors(dx, y + 2, dz) || Math.floorMod(dx * 2 + dz, 3) == 0) {
					continue;
				}
				for (Direction out : Direction.Plane.HORIZONTAL) {
					BlockPos at = new BlockPos(HOUSE_X + dx, y + 2, HOUSE_Z + dz);
					Cell wall = cells.get(at.relative(out.getOpposite()));
					if (!cells.containsKey(at) && wall != null && wall.state().getBlock() != Blocks.GLASS && !wall.state().is(ModBlocks.EGG_SKETCH)) {
						set(at, ModBlocks.EGG_SKETCH.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, out));
					}
				}
			}
		}
		for (int high = y + 6; high < HOUSE_HIGH && indoors(0, high, 0); high++) {
			house(0, high, 0, Blocks.IRON_CHAIN);
		}
		house(0, y + 5, 0, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
	}

	/** Carrots on one side of the path, flowers on the other, and the path round to the boards by the line. */
	private void garden() {
		for (int x = -64; x <= -54; x++) {
			for (int z = 9; z <= 14; z++) {
				floor.add(key(x, z));
				boolean path = Math.abs(x + 59) <= 1 || z >= 12 && z <= 13 && x > -59;
				if (path) {
					set(x, 0, z, Blocks.DIRT_PATH);
				} else if (x <= -61) {
					if (x == -64 || z == 9 || z == 14 || x == -61) {
						set(x, 1, z, Blocks.CHERRY_FENCE);
					} else if (x == -62 && z == 12) {
						set(x, 0, z, Blocks.WATER);
					} else {
						set(x, 0, z, Blocks.FARMLAND.defaultBlockState().setValue(BlockStateProperties.MOISTURE, 7));
						set(x, 1, z, Blocks.CARROTS.defaultBlockState().setValue(BlockStateProperties.AGE_7, 7));
					}
				} else if (z < 11) {
					Block[] flowers = {Blocks.PINK_TULIP, Blocks.ALLIUM, Blocks.DANDELION, Blocks.WHITE_TULIP, Blocks.CORNFLOWER};
					set(x, 1, z, flowers[Math.floorMod(x * 2 + z, flowers.length)]);
				}
			}
		}
		set(-61, 1, 12, Blocks.CHERRY_FENCE_GATE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
	}

	/** Boards beside the belts and round the vats, and paths to them from the trail. */
	private void deck() {
		for (int x = -99; x <= -39; x++) {
			for (int z = -9; z <= EggStore.LINE + 2; z++) {
				int near = 9;
				for (int dx = -2; dx <= 2; dx++) {
					for (int dz = -2; dz <= 2; dz++) {
						if (belts.containsKey(key(x + dx, z + dz))) {
							near = Math.min(near, Math.max(Math.abs(dx), Math.abs(dz)));
						}
					}
				}
				boolean vats = x >= -49 && z >= -9 && z <= 13;
				boolean basket = x >= -91 && x <= -87 && z >= 6 && z <= 8;
				if (near <= 2 || vats || basket) {
					set(x, 0, z, near <= 1 ? Blocks.CHERRY_PLANKS : Blocks.BIRCH_PLANKS);
				}
			}
		}
		for (int x : new int[] {-41, -53, -76, -92}) {
			for (int dx = -1; dx <= 1; dx++) {
				for (int z = -15; z <= -10; z++) {
					set(x + dx, 0, z, Blocks.DIRT_PATH);
				}
			}
		}
		for (int middle : new int[] {-76, -92}) {
			for (int dx = -1; dx <= 1; dx++) {
				for (int z = -9; z <= 7; z++) {
					if (!cells.containsKey(new BlockPos(middle + dx, 0, z))) {
						set(middle + dx, 0, z, Blocks.DIRT_PATH);
					}
				}
			}
		}
	}
}
