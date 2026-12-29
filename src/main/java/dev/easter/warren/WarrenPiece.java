// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.warren;

import dev.easter.Easter;
import dev.easter.bunny.EasterBunny;
import dev.easter.factory.EggLine;
import dev.easter.factory.FactoryBlockEntity;
import dev.easter.factory.FactoryPlan;
import dev.easter.factory.IngredientHopperBlockEntity;
import dev.easter.factory.WorkerRabbit;
import dev.easter.registry.ModBlocks;
import dev.easter.registry.ModEntities;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.GrowingPlantHeadBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.loot.LootTable;

/** Builds the {@link WarrenShape}, a chunk at a time: the mound, the path and the cavern, all in one piece. */
public class WarrenPiece extends StructurePiece {
	/** How thick the walls are where there's a cave, water or lava behind them. */
	private static final int WALL = 3;
	private static final ResourceKey<LootTable> TREASURE = ResourceKey.create(Registries.LOOT_TABLE, Easter.id("chests/treasure"));
	private static final int UPDATE = Block.UPDATE_CLIENTS;

	/** The mound: its middle, and the highest block of the ground there. */
	private final BlockPos mound;
	private final int floor;
	/** Four ways round, and those again mirrored (4 to 7). */
	private final int turn;
	private final long seed;
	private volatile WarrenShape shape;

	WarrenPiece(BlockPos mound, int floor, int turn, long seed) {
		super(Warren.PIECE, 0, new BoundingBox(mound.getX() - WarrenShape.REACH, floor - 10, mound.getZ() - WarrenShape.REACH,
				mound.getX() + WarrenShape.REACH, mound.getY() + WarrenShape.MOUND_HIGH + 4, mound.getZ() + WarrenShape.REACH));
		this.mound = mound;
		this.floor = floor;
		this.turn = turn;
		this.seed = seed;
	}

	public WarrenPiece(CompoundTag tag) {
		super(Warren.PIECE, tag);
		mound = BlockPos.of(tag.getLongOr("Mound", 0));
		floor = tag.getIntOr("Floor", 0);
		turn = tag.getIntOr("Turn", 0);
		seed = tag.getLongOr("Seed", 0);
	}

	@Override
	protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
		tag.putLong("Mound", mound.asLong());
		tag.putInt("Floor", floor);
		tag.putInt("Turn", turn);
		tag.putLong("Seed", seed);
	}

	/** Worked out when it's first wanted. Two threads may both do it, and get the same. */
	WarrenShape shape() {
		WarrenShape known = shape;
		if (known == null) {
			shape = known = new WarrenShape(seed, mound.getY(), floor);
		}
		return known;
	}

	/** Where a place in the shape is in the world. */
	static BlockPos out(BlockPos mound, int turn, int x, int z) {
		int flip = turn >= 4 ? -z : z;
		return switch (turn & 3) {
			case 0 -> mound.offset(x, 0, flip);
			case 1 -> mound.offset(-flip, 0, x);
			case 2 -> mound.offset(-x, 0, -flip);
			default -> mound.offset(flip, 0, -x);
		};
	}

	/** And the other way: x and z in the shape, of a place in the world. */
	static int[] in(BlockPos mound, int turn, int worldX, int worldZ) {
		int dx = worldX - mound.getX(), dz = worldZ - mound.getZ();
		int x = switch (turn & 3) {
			case 0 -> dx;
			case 1 -> dz;
			case 2 -> -dx;
			default -> -dz;
		};
		int flip = switch (turn & 3) {
			case 0 -> dz;
			case 1 -> -dx;
			case 2 -> -dz;
			default -> dx;
		};
		return new int[] {x, turn >= 4 ? -flip : flip};
	}

	boolean inBiome(int x, int y, int z) {
		int[] at = in(mound, turn, x, z);
		return shape().inBiome(at[0], y, at[1]);
	}

	@Override
	public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox chunk,
			ChunkPos chunkPos, BlockPos reference) {
		new Builder(level, chunk).build();
	}

	/** One chunk's worth of building. */
	private final class Builder {
		private final WorldGenLevel level;
		private final BoundingBox chunk;
		private final WarrenShape shape = shape();
		private final int minX, minZ;
		private final List<?>[][] columns = new List<?>[16 + 2 * WALL][16 + 2 * WALL];
		private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		/** The column being built, in the world and in the shape. */
		private int worldX, worldZ, x, z;

		Builder(WorldGenLevel level, BoundingBox chunk) {
			this.level = level;
			this.chunk = chunk;
			minX = chunk.minX();
			minZ = chunk.minZ();
		}

		@SuppressWarnings("unchecked")
		private List<WarrenShape.Gap> gaps(int i, int j) {
			return (List<WarrenShape.Gap>) columns[i + WALL][j + WALL];
		}

		private void column(int i, int j) {
			worldX = minX + i;
			worldZ = minZ + j;
			int[] at = in(mound, turn, worldX, worldZ);
			x = at[0];
			z = at[1];
		}

		private void set(int y, BlockState state) {
			level.setBlock(pos.set(worldX, y, worldZ), state, UPDATE);
		}

		private void set(int y, Block block) {
			set(y, block.defaultBlockState());
		}

		private BlockState get(int y) {
			return level.getBlockState(pos.set(worldX, y, worldZ));
		}

		void build() {
			boolean any = false;
			for (int i = -WALL; i < 16 + WALL; i++) {
				for (int j = -WALL; j < 16 + WALL; j++) {
					column(i, j);
					List<WarrenShape.Gap> gaps = shape.column(x, z);
					columns[i + WALL][j + WALL] = gaps;
					any |= !gaps.isEmpty();
				}
			}
			for (int i = 0; i < 16; i++) {
				for (int j = 0; j < 16; j++) {
					column(i, j);
					mound();
				}
			}
			if (!any) {
				return;
			}
			for (int i = 0; i < 16; i++) {
				for (int j = 0; j < 16; j++) {
					column(i, j);
					walls(i, j);
				}
			}
			for (int i = 0; i < 16; i++) {
				for (int j = 0; j < 16; j++) {
					column(i, j);
					for (WarrenShape.Gap gap : gaps(i, j)) {
						if (gap.cavern()) {
							cavern(gap);
						} else {
							path(gap);
						}
					}
				}
			}
			for (WarrenShape.Tree tree : shape.trees) {
				tree(tree);
			}
			for (int i = 0; i < 16; i++) {
				for (int j = 0; j < 16; j++) {
					column(i, j);
					door();
				}
			}
			shape.caves.forEach(this::treasure);
			factory();
			animals();
		}

		/** The part of the egg factory in this chunk, and its workers. */
		private void factory() {
			Mirror mirror = turn >= 4 ? Mirror.LEFT_RIGHT : Mirror.NONE;
			Rotation rotation = Rotation.values()[turn & 3];
			FactoryPlan plan = FactoryPlan.PLAN;
			plan.cells.forEach((at, cell) -> {
				BlockPos world = out(mound, turn, at.getX(), at.getZ()).atY(floor + at.getY());
				if (!chunk.isInside(world)) {
					return;
				}
				level.setBlock(world, cell.state().mirror(mirror).rotate(rotation), UPDATE);
				if (cell.state().getBlock() instanceof CrossCollisionBlock || cell.state().getBlock() instanceof WallBlock) {
					level.getChunk(world).markPosForPostProcessing(world);
				}
				String says = plan.signs.get(at);
				if (says != null && level.getBlockEntity(world) instanceof SignBlockEntity sign) {
					List<Component> lines = IntStream.rangeClosed(1, SignText.LINES).<Component>mapToObj(line -> Component.translatable(says + "." + line)).toList();
					// Loaded, not set: setting it needs a level, and there isn't one until the chunk is done.
					CompoundTag tag = new CompoundTag();
					tag.store("front_text", SignText.CODEC, level.registryAccess().createSerializationContext(NbtOps.INSTANCE), new SignText(lines, lines, DyeColor.BLACK, false));
					tag.putBoolean("is_waxed", true);
					sign.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
				}
				if (at.equals(plan.lectern) && level.getBlockEntity(world) instanceof LecternBlockEntity stand) {
					CompoundTag tag = new CompoundTag();
					tag.store("Book", ItemStack.CODEC, level.registryAccess().createSerializationContext(NbtOps.INSTANCE), EasterBunny.notebook());
					stand.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
				}
				if (level.getBlockEntity(world) instanceof FactoryBlockEntity be) {
					be.set(cell.along(), cell.load(), cell.after());
				} else if (level.getBlockEntity(world) instanceof IngredientHopperBlockEntity be) {
					be.setChute(out(mound, turn, plan.chute.getX(), plan.chute.getZ()).atY(floor + plan.chute.getY()).subtract(world), plan.collect * EggLine.TICKS_PER_BLOCK);
				}
			});
			for (FactoryPlan.Post post : plan.posts) {
				BlockPos world = out(mound, turn, post.x(), post.z()).atY(floor + post.y());
				if (chunk.isInside(world)) {
					WorkerRabbit rabbit = ModEntities.WORKER_RABBIT.create(level.getLevel(), EntitySpawnReason.STRUCTURE);
					if (rabbit != null) {
						rabbit.employ(world, post.job(), rotation.rotate(mirror.mirror(post.facing())), Math.floorMod(post.x() * 3 + post.z(), WorkerRabbit.COATS));
						level.addFreshEntity(rabbit);
					}
				}
			}
			BlockPos garden = out(mound, turn, plan.bunny.getX(), plan.bunny.getZ()).atY(floor + plan.bunny.getY());
			EasterBunny bunny = chunk.isInside(garden) ? ModEntities.EASTER_BUNNY.create(level.getLevel(), EntitySpawnReason.STRUCTURE) : null;
			if (bunny != null) {
				bunny.settle(garden, place(plan.studio), place(plan.desk));
				level.addFreshEntity(bunny);
			}
			for (int[] cow : plan.cows) {
				BlockPos world = out(mound, turn, cow[0], cow[1]).atY(floor + 1);
				Mob mob = chunk.isInside(world) ? EntityTypes.COW.create(level.getLevel(), EntitySpawnReason.STRUCTURE) : null;
				if (mob != null) {
					mob.snapTo(world.getX() + 0.5, world.getY(), world.getZ() + 0.5, 0, 0);
					mob.finalizeSpawn(level, level.getCurrentDifficultyAt(world), EntitySpawnReason.STRUCTURE, null);
					mob.setPersistenceRequired();
					level.addFreshEntity(mob);
				}
			}
		}

		private BlockPos place(BlockPos at) {
			return out(mound, turn, at.getX(), at.getZ()).atY(floor + at.getY());
		}

		private void mound() {
			int ground = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, worldX, worldZ) - 1, top = shape.mound(x, z, ground);
			if (top <= ground) {
				return;
			}
			if (!get(ground).isAir() && !get(ground).is(Blocks.WATER)) {
				set(ground, Blocks.DIRT);
			}
			for (int y = ground + 1; y <= top; y++) {
				set(y, y == top ? Blocks.GRASS_BLOCK : Blocks.DIRT);
			}
			double dice = shape.dice(x, 50, z);
			if (dice < 0.4) {
				set(top + 1, dice < 0.2 ? Blocks.SHORT_GRASS.defaultBlockState() : flower(dice * 5 - 1));
			}
		}

		/** Closes off whatever caves, water and lava there are round the open spaces, and gives the rock its look. */
		private void walls(int i, int j) {
			int low = floor - 10, size = mound.getY() + WarrenShape.MOUND_HIGH + 8 - low;
			byte[] near = new byte[size]; // 1: within the thickness of the walls, 2: at the surface of them, 3: open
			float[] along = new float[size]; // how far along the path the nearest of it is, or 9 for the cavern
			for (int di = -WALL; di <= WALL; di++) {
				for (int dj = -WALL; dj <= WALL; dj++) {
					int off = Math.max(Math.abs(di), Math.abs(dj));
					for (WarrenShape.Gap gap : gaps(i + di, j + dj)) {
						for (int y = gap.ground() - WALL + 1; y < gap.top() + WALL; y++) {
							boolean open = y > gap.ground() && y < gap.top();
							byte what = (byte) (off == 0 && open ? 3 : off <= 1 && y >= gap.ground() && y <= gap.top() ? 2 : 1);
							if (y >= low && y < low + size && what > near[y - low]) {
								near[y - low] = what;
								along[y - low] = gap.cavern() ? 9 : (float) (gap.s() / shape.length());
							}
						}
					}
				}
			}
			int ground = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, worldX, worldZ) - 1;
			for (int k = 0; k < size; k++) {
				int y = low + k;
				if (near[k] == 0 || near[k] == 3 || y > ground - (near[k] == 2 && along[k] < 0.1 ? 0 : 1)) {
					continue;
				}
				if (near[k] == 2) {
					set(y, along[k] > 8 ? rock(y) : lining(y, along[k]));
				} else {
					BlockState was = get(y);
					if (was.isAir() || !was.getFluidState().isEmpty() || was.getBlock() instanceof FallingBlock || !was.canOcclude()) {
						set(y, y < 0 ? Blocks.DEEPSLATE : Blocks.STONE);
					}
				}
			}
		}

		/** The cavern's bare rock: mossy in patches. */
		private BlockState rock(int y) {
			double moss = shape.noise((x + z) / 5.0, y / 4.0 + z / 9.0, 20);
			double dice = shape.dice(x, y, z);
			return (moss > 0.05 ? Blocks.MOSS_BLOCK : dice < 0.2 ? Blocks.MOSSY_COBBLESTONE : dice < 0.4 ? Blocks.ANDESITE : dice < 0.5 ? Blocks.TUFF : Blocks.STONE)
					.defaultBlockState();
		}

		/** The sides of the path: earth by the door, then stone, then green as the cavern gets near. 0, 1 or 2. */
		private int zone(int y, double along) {
			double at = along + (shape.dice(x, y, z) - 0.5) * 0.12;
			return at < 0.28 ? 0 : at < 0.62 ? 1 : 2;
		}

		private BlockState lining(int y, double along) {
			double dice = shape.dice(x, y + 1000, z);
			return (switch (zone(y, along)) {
				case 0 -> dice < 0.35 ? Blocks.ROOTED_DIRT : dice < 0.5 ? Blocks.COARSE_DIRT : dice < 0.65 ? Blocks.PACKED_MUD : Blocks.DIRT;
				case 1 -> dice < 0.2 ? Blocks.COBBLESTONE : dice < 0.35 ? Blocks.ANDESITE : dice < 0.42 ? Blocks.MOSSY_COBBLESTONE : Blocks.STONE;
				default -> dice < 0.6 ? Blocks.MOSS_BLOCK : dice < 0.8 ? Blocks.MOSSY_COBBLESTONE : Blocks.STONE;
			}).defaultBlockState();
		}

		private void path(WarrenShape.Gap gap) {
			double along = gap.s() / shape.length();
			int ground = gap.ground(), zone = zone(gap.feet(), along);
			boolean outside = x < WarrenShape.DOOR;
			int top = outside ? gap.top() + 5 : gap.top();
			for (int y = gap.bottom(); y < top; y++) {
				set(y, Blocks.AIR);
			}
			boolean trodden = gap.off() < 1.7;
			set(ground, zone == 0 ? (trodden ? Blocks.PACKED_MUD : Blocks.COARSE_DIRT) : zone == 1 ? (trodden ? Blocks.COBBLESTONE : Blocks.STONE)
					: trodden ? Blocks.MOSSY_COBBLESTONE : Blocks.MOSS_BLOCK);
			if (gap.slab()) {
				set(ground + 1, zone == 0 ? Blocks.MUD_BRICK_SLAB : zone == 1 ? Blocks.COBBLESTONE_SLAB : Blocks.MOSSY_COBBLESTONE_SLAB);
			}
			for (int y = ground - 1; outside && y > ground - 7 && (get(y).isAir() || get(y).canBeReplaced()); y--) {
				set(y, Blocks.DIRT);
			}
			double dice = shape.dice(x, gap.feet() + 2000, z);
			if (outside) {
				return;
			}
			// Lights: lanterns as far as the green part, then sunstone in the roof.
			boolean middle = gap.off() < 0.75;
			int beat = Math.floorMod((int) gap.s(), 7);
			if (zone < 2 && middle && beat == 0 && !lit(gap)) {
				set(gap.top() - 1, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
			} else if (zone == 2 && gap.off() < 1.6 && beat < 3) {
				set(gap.top(), ModBlocks.SUNSTONE);
			} else if (zone == 0 && dice < 0.12) {
				set(gap.top(), Blocks.ROOTED_DIRT);
				set(gap.top() - 1, Blocks.HANGING_ROOTS);
			} else if (zone == 2 && !trodden && gap.top() - gap.bottom() > 2 && dice > 0.85) {
				vines(gap.top() - 1, 1);
			}
			if (zone == 2 && !trodden && !gap.slab() && dice < 0.55) {
				set(ground, Blocks.MOSS_BLOCK);
				set(ground + 1, dice < 0.2 ? Blocks.FERN.defaultBlockState() : dice < 0.38 ? Blocks.SHORT_GRASS.defaultBlockState()
						: dice < 0.47 ? Blocks.MOSS_CARPET.defaultBlockState() : flower(shape.dice(x, 60, z)));
			}
		}

		/** Whether the block next to this one already has the lantern, so there's one at a time. */
		private boolean lit(WarrenShape.Gap gap) {
			for (int[] d : new int[][] {{-1, 0}, {0, -1}, {-1, -1}, {1, -1}}) {
				for (WarrenShape.Gap other : shape.column(x + d[0], z + d[1])) {
					if (!other.cavern() && Math.abs(other.s() - gap.s()) < 7 && other.off() < 0.75 && Math.floorMod((int) other.s(), 7) == 0) {
						return true;
					}
				}
			}
			return false;
		}

		/** The round doorway in the front of the mound, framed in wood, with a lantern over it. */
		private void door() {
			int into = x - (WarrenShape.DOOR - 1), feet = mound.getY() + 1;
			if (into < 0 || into > 1 || Math.abs(z) > 4) {
				return;
			}
			for (int y = feet; y <= feet + 7; y++) {
				double r = Math.hypot(z, y - (feet + 2));
				if (r < 2.6) {
					set(y, Blocks.AIR);
				} else if (r < 3.9) {
					set(y, into == 0 ? Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, (turn & 1) == 0 ? Direction.Axis.X : Direction.Axis.Z)
							: Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState());
				}
			}
			if (into == 0 && z == 0) {
				set(feet + 4, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
			}
		}

		/** The arch into the cavern: old brickwork, with painted stones and lit ones set in the ring that stands out. */
		private BlockState masonry(int y, int ring) {
			double round = shape.roundGate(y, z) * 36, dice = shape.dice(x, y, z);
			int which = Math.floorMod((int) Math.round(round), 36);
			if (ring == 2 && which % 3 == 0) {
				return (switch (which / 3 % 4) {
					case 0 -> Blocks.CONCRETE.pink();
					case 1 -> Blocks.CONCRETE.lightBlue();
					case 2 -> ModBlocks.SUNSTONE;
					default -> Blocks.CONCRETE.lime();
				}).defaultBlockState();
			}
			return (dice < 0.45 ? Blocks.MOSSY_STONE_BRICKS : dice < 0.55 ? Blocks.CRACKED_STONE_BRICKS : dice < 0.65 && ring == 2 ? Blocks.MOSSY_COBBLESTONE : Blocks.STONE_BRICKS)
					.defaultBlockState();
		}

		private void cavern(WarrenShape.Gap gap) {
			int ground = gap.ground(), roof = gap.top();
			double water = shape.water(x, z);
			double chocolate = shape.chocolate(x, z);
			boolean sweet = chocolate > 0 && ground == floor, wet = water > 0 && ground == floor, trail = gap.off() < 2.4, hill = trail && gap.s() < shape.down + 2;
			double edge = shape.edge(x, z);
			boolean solid = shape.pillar(x, ground + 1, z) || shape.cliff(x, ground + 1, z);
			for (int y = gap.bottom(); y < roof; y++) {
				int fall = shape.fall(x, y, z), pour = shape.pour(x, y, z);
				int gate = shape.gate(x, y, z);
				if (gate > 0) {
					set(y, gate == 3 ? rock(y) : masonry(y, gate));
				} else if (fall > 0) {
					set(y, fall == 1 ? Blocks.WATER.defaultBlockState() : Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, fall == 2 ? 1 : 8));
				} else if (pour > 0) {
					set(y, pour == 1 ? ModBlocks.CHOCOLATE.defaultBlockState() : ModBlocks.CHOCOLATE.defaultBlockState().setValue(LiquidBlock.LEVEL, pour == 2 ? 1 : 8));
				} else if (shape.pillar(x, y, z) || shape.cliff(x, y, z)) {
					set(y, rock(y));
				} else {
					set(y, shape.daylight(x, y, z, gap) && !shape.inCave(x, y, z) ? ModBlocks.DAYLIGHT : Blocks.AIR);
				}
			}
			if (shape.inGate(x, z)) {
				set(roof, rock(roof));
				for (int y = ground - 1; y <= ground; y++) {
					set(y, masonry(y, 1));
				}
				return;
			}
			roof(gap, edge);
			WarrenShape.Cave cave = shape.cave(x, z);
			if (cave != null && cave.fall() == 0 && cave.offMiddle(x, z) > cave.r()) {
				if (edge < 1.05) {
					vines(gap.top() - 1, 2); // hides the way in
				} else if (cave.offPassage(x, z) < 0.8 && Math.floorMod(x + z, 4) == 0) {
					set(roof, ModBlocks.SUNSTONE); // a glow through the vines
				}
			}
			// The ground.
			if (sweet) {
				int deep = Math.min(3, 1 + (int) (chocolate / 1.3));
				for (int y = floor; y > floor - deep; y--) {
					set(y, ModBlocks.CHOCOLATE);
				}
				set(floor - deep, Blocks.PACKED_MUD);
				set(floor - deep - 1, Blocks.STONE);
				return;
			}
			if (wet) {
				int deep = Math.min(4, 1 + (int) (water / 1.6));
				for (int y = floor; y > floor - deep; y--) {
					set(y, Blocks.WATER);
				}
				set(floor - deep, shape.dice(x, 70, z) < 0.4 ? Blocks.CLAY : Blocks.SAND);
				set(floor - deep - 1, Blocks.STONE);
				if (water > 1.2 && shape.dice(x, 71, z) < 0.07 && Math.abs(x - WarrenShape.POND_X) > 4) {
					set(floor + 1, Blocks.LILY_PAD);
				}
				return;
			}
			for (int y = ground - 2; y < ground; y++) {
				set(y, Blocks.DIRT);
			}
			double steep = edge > 0.8 ? shape.noise(x / 4.0, z / 4.0, 21) : -1;
			boolean stony = steep > 0.15;
			set(ground, solid || stony ? rock(ground) : trail && gap.off() < 1.8 ? (hill ? Blocks.MOSSY_COBBLESTONE : Blocks.DIRT_PATH).defaultBlockState()
					: water > -1.5 && shape.dice(x, 72, z) < 0.4 ? Blocks.MOSS_BLOCK.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState());
			if (gap.slab()) {
				set(ground + 1, Blocks.MOSSY_COBBLESTONE_SLAB);
				return;
			}
			if (solid || cave != null || FactoryPlan.PLAN.covers(x, z)) {
				return;
			}
			if (gap.off() > 2.4 && gap.off() < 3.4 && Math.floorMod((int) gap.s(), 15) == 0 && gap.s() > shape.arrives + 8 && !lamp()) {
				set(ground + 1, Blocks.SPRUCE_FENCE);
				set(ground + 2, Blocks.SPRUCE_FENCE);
				set(ground + 3, Blocks.LANTERN);
				return;
			}
			if (trail) {
				return;
			}
			if (shape.offMouth(x, z) < 5.5 && shape.dice(x, 76, z) < 0.45) { // a hint that there's something here
				set(ground, Blocks.MOSS_BLOCK);
				set(ground + 1, Blocks.PINK_PETALS.defaultBlockState().setValue(BlockStateProperties.FLOWER_AMOUNT, 1 + (int) (shape.dice(x, 77, z) * 4)));
				return;
			}
			double dice = shape.dice(x, 73, z), blooms = shape.noise(x / 7.0, z / 7.0, 22);
			if (stony) {
				if (dice < 0.3) {
					set(ground + 1, dice < 0.12 ? rock(ground + 1) : Blocks.MOSS_CARPET.defaultBlockState());
				}
			} else if (blooms > 0.25 && dice < 0.5) {
				set(ground + 1, flower((blooms - 0.25) * 1.3 + dice * 0.2));
			} else if (dice < 0.28) {
				set(ground + 1, Blocks.SHORT_GRASS);
			} else if (dice < 0.34) {
				set(ground + 1, Blocks.FERN);
			} else if (dice < 0.35) {
				set(ground + 1, dice < 0.345 ? Blocks.FLOWERING_AZALEA : Blocks.AZALEA);
			}
		}

		private boolean lamp() {
			for (int dx = -2; dx <= 0; dx++) {
				for (int dz = -2; dz <= 2; dz++) {
					if (dx == 0 && dz >= 0) {
						continue;
					}
					for (WarrenShape.Gap other : shape.column(x + dx, z + dz)) {
						if (other.cavern() && other.off() > 2.4 && other.off() < 3.4 && Math.floorMod((int) other.s(), 15) == 0) {
							return true;
						}
					}
				}
			}
			return false;
		}

		/** A blue sky with clouds and a sun over most of the roof, with moss and rock showing through towards the walls, and vines. */
		private void roof(WarrenShape.Gap gap, double edge) {
			WarrenShape.Roof made = shape.roofing(x, z, edge);
			boolean sun = made != WarrenShape.Roof.ROCK;
			set(gap.top(), switch (made) {
				case ROCK -> rock(gap.top());
				case SKY -> ModBlocks.SKYSTONE.defaultBlockState();
				case CLOUD -> ModBlocks.CLOUDSTONE.defaultBlockState();
				case SUN -> ModBlocks.SUNSTONE.defaultBlockState();
			});
			if (Math.hypot(x - WarrenShape.SUN_X, z - WarrenShape.SUN_Z) <= WarrenShape.SUN_R + 1) {
				for (int y = floor + WarrenShape.SUN_UP - WarrenShape.SUN_R; y <= gap.top(); y++) {
					if (shape.sun(x, y, z)) {
						set(y, ModBlocks.SUNSTONE);
					}
				}
				return;
			}
			double dice = shape.dice(x, 74, z);
			if (dice < (sun ? 0.004 : 0.09) && gap.top() - gap.bottom() > 14 && get(gap.top() - 1).isAir()) {
				vines(gap.top() - 1, 3 + (int) (shape.dice(x, 75, z) * 8));
			} else if (!sun && dice > 0.98 && get(gap.top() - 1).isAir() && edge < 0.9) {
				set(gap.top() - 1, Blocks.SPORE_BLOSSOM);
			}
		}

		private void vines(int top, int length) {
			for (int i = 0; i < length; i++) {
				boolean berries = shape.dice(x, top - i, z) < 0.25;
				set(top - i, i == length - 1 ? Blocks.CAVE_VINES.defaultBlockState().setValue(GrowingPlantHeadBlock.AGE, GrowingPlantHeadBlock.MAX_AGE).setValue(CaveVines.BERRIES, berries)
						: Blocks.CAVE_VINES_PLANT.defaultBlockState().setValue(CaveVines.BERRIES, berries));
			}
		}

		private BlockState flower(double pick) {
			Block[] flowers = {Blocks.OXEYE_DAISY, Blocks.PINK_TULIP, Blocks.WHITE_TULIP, Blocks.DANDELION, Blocks.ALLIUM, Blocks.ORANGE_TULIP, Blocks.AZURE_BLUET, Blocks.CORNFLOWER};
			return flowers[Math.floorMod((int) (pick * flowers.length), flowers.length)].defaultBlockState();
		}

		private void tree(WarrenShape.Tree tree) {
			int reach = (int) Math.ceil(tree.r()) + 1;
			List<int[]> trunk = new ArrayList<>();
			WarrenShape.Gap under = null;
			for (WarrenShape.Gap gap : shape.column(tree.x(), tree.z())) {
				if (gap.cavern()) {
					under = gap;
				}
			}
			if (under == null) {
				return;
			}
			int foot = under.ground() + 1, crown = foot + tree.trunk();
			Block log = tree.kind() == 1 ? Blocks.OAK_LOG : Blocks.CHERRY_LOG;
			for (int dx = -reach; dx <= reach; dx++) {
				for (int dz = -reach; dz <= reach; dz++) {
					BlockPos at = out(mound, turn, tree.x() + dx, tree.z() + dz);
					if (at.getX() < chunk.minX() || at.getX() > chunk.maxX() || at.getZ() < chunk.minZ() || at.getZ() > chunk.maxZ()) {
						continue;
					}
					worldX = at.getX();
					worldZ = at.getZ();
					x = tree.x() + dx;
					z = tree.z() + dz;
					for (int y = crown - 2; y <= crown + reach; y++) {
						double far = Math.sqrt(dx * dx + dz * dz + Math.pow((y - crown) * 1.35, 2)) + (shape.dice(x, y, z) - 0.5) * 0.9;
						if (far <= tree.r() && get(y).isAir()) {
							Block leaves = tree.kind() == 1 ? (shape.dice(x, y, z + 7) < 0.3 ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.AZALEA_LEAVES) : Blocks.CHERRY_LEAVES;
							set(y, leaves.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
						}
					}
					if (dx == 0 && dz == 0) {
						set(foot - 1, Blocks.DIRT);
						for (int y = foot; y <= crown; y++) {
							set(y, log.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y));
						}
					}
				}
			}
		}

		/** What's in a small cave: a chest at the back, facing the way in, and a different look for each. */
		private void treasure(WarrenShape.Cave cave) {
			int reach = (int) Math.ceil(cave.r()), foot = cave.level() + 1;
			double inX = cave.x() - cave.mouthX(), inZ = cave.z() - cave.mouthZ(), far = Math.hypot(inX, inZ);
			int chestX = cave.x() + (int) Math.round(inX / far * (cave.r() - 2)), chestZ = cave.z() + (int) Math.round(inZ / far * (cave.r() - 2));
			for (int dx = -reach; dx <= reach; dx++) {
				for (int dz = -reach; dz <= reach; dz++) {
					BlockPos at = out(mound, turn, cave.x() + dx, cave.z() + dz);
					if (at.getX() < chunk.minX() || at.getX() > chunk.maxX() || at.getZ() < chunk.minZ() || at.getZ() > chunk.maxZ()) {
						continue;
					}
					worldX = at.getX();
					worldZ = at.getZ();
					x = cave.x() + dx;
					z = cave.z() + dz;
					if (!shape.inCave(x, foot, z) || cave.offMiddle(x, z) > cave.r()) {
						continue;
					}
					if (x == chestX && z == chestZ) {
						Direction out = Math.abs(inX) > Math.abs(inZ) ? (inX > 0 ? Direction.WEST : Direction.EAST) : inZ > 0 ? Direction.NORTH : Direction.SOUTH;
						BlockState chest = Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, out);
						set(foot, chest.mirror(turn >= 4 ? Mirror.LEFT_RIGHT : Mirror.NONE).rotate(Rotation.values()[turn & 3]));
						RandomizableContainer.setBlockEntityLootTable(level, level.getRandom(), pos.set(worldX, foot, worldZ).immutable(), TREASURE);
						continue;
					}
					boolean beside = Math.abs(x - chestX) <= 1 && Math.abs(z - chestZ) <= 1;
					boolean clear = cave.offPassage(x, z) < 1.2 || beside;
					furnish(cave.kind(), foot, cave.offMiddle(x, z) / cave.r(), clear, shape.dice(x, 95, z), shape.dice(x, 96, z));
					if (dx == 0 && dz == 0) {
						for (int y = foot; y < foot + 12; y++) {
							if (!get(y).isAir()) {
								set(y - 1, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
								break;
							}
						}
					}
				}
			}
		}

		/** One column of a small cave. {@code off}: 0 in the middle of it, 1 at the wall. */
		private void furnish(int kind, int foot, double off, boolean clear, double dice, double pick) {
			boolean edge = off > 0.62 && !clear;
			switch (kind) {
				case 0 -> { // gold behind the waterfall
					if (edge && dice < 0.45) {
						set(foot, pick < 0.4 ? Blocks.RAW_GOLD_BLOCK : pick < 0.55 ? Blocks.GOLD_BLOCK : Blocks.GILDED_BLACKSTONE);
					} else if (edge && dice < 0.6) {
						candles(foot, DyeColor.YELLOW, pick);
					}
				}
				case 1 -> { // crystals
					if (dice < 0.5) {
						set(foot - 1, Blocks.AMETHYST_BLOCK);
						if (edge) {
							set(foot, pick < 0.35 ? Blocks.AMETHYST_BLOCK : Blocks.AMETHYST_CLUSTER);
							if (pick < 0.35) {
								set(foot + 1, Blocks.AMETHYST_CLUSTER);
							}
						}
					}
				}
				case 2 -> { // a nest
					set(foot - 1, Blocks.HAY_BLOCK);
					if (edge && dice < 0.7) {
						set(foot, pick < 0.35 ? Blocks.HAY_BLOCK : ModBlocks.EGG_HEAP);
					} else if (!clear && dice < 0.35) {
						set(foot, ModBlocks.EGG_HEAP);
					}
				}
				case 3 -> { // the chocolate cellar
					set(foot - 1, dice < 0.5 ? Blocks.PACKED_MUD : Blocks.MUD_BRICKS);
					if (edge && dice < 0.6) {
						set(foot, pick < 0.4 ? ModBlocks.DARK_CHOCOLATE : pick < 0.75 ? ModBlocks.MILK_CHOCOLATE : ModBlocks.WHITE_CHOCOLATE);
					} else if (edge && dice < 0.75) {
						candles(foot, DyeColor.PINK, pick);
					}
				}
				case 4 -> { // a secret garden
					set(foot - 1, Blocks.GRASS_BLOCK);
					if (edge && dice < 0.15) {
						set(foot - 1, Blocks.SHROOMLIGHT);
					} else if (!clear && dice < 0.75) {
						set(foot, dice < 0.3 ? Blocks.FLOWERING_AZALEA.defaultBlockState() : flower(pick));
					}
				}
				default -> { // mushrooms
					set(foot - 1, Blocks.MYCELIUM);
					if (edge && dice < 0.3) {
						set(foot, Blocks.MUSHROOM_STEM);
						set(foot + 1, pick < 0.3 ? Blocks.SHROOMLIGHT : pick < 0.7 ? Blocks.RED_MUSHROOM_BLOCK : Blocks.BROWN_MUSHROOM_BLOCK);
					} else if (!clear && dice < 0.5) {
						set(foot, pick < 0.5 ? Blocks.RED_MUSHROOM : Blocks.BROWN_MUSHROOM);
					}
				}
			}
		}

		private void candles(int y, DyeColor colour, double pick) {
			set(y, Blocks.DYED_CANDLE.pick(colour).defaultBlockState().setValue(CandleBlock.CANDLES, 1 + (int) (pick * 4)).setValue(CandleBlock.LIT, true));
		}

		/** A few rabbits and chickens to start with. More turn up by themselves. */
		private void animals() {
			for (int k = 0; k < 26; k++) {
				int ax = WarrenShape.MIDDLE + (int) ((shape.dice(k, 90, 0) * 2 - 1) * 55), az = (int) ((shape.dice(k, 91, 0) * 2 - 1) * 38);
				BlockPos at = out(mound, turn, ax, az);
				if (at.getX() < chunk.minX() || at.getX() > chunk.maxX() || at.getZ() < chunk.minZ() || at.getZ() > chunk.maxZ() || shape.water(ax, az) > -1 || FactoryPlan.PLAN.covers(ax, az)) {
					continue;
				}
				for (WarrenShape.Gap gap : shape.column(ax, az)) {
					BlockPos feet = at.atY(gap.bottom());
					if (gap.cavern() && level.getBlockState(feet).getCollisionShape(level, feet).isEmpty() && level.getBlockState(feet.above()).isAir()) {
						EntityType<? extends Mob> type = k % 5 < 3 ? EntityTypes.RABBIT : EntityTypes.CHICKEN;
						Mob mob = type.create(level.getLevel(), EntitySpawnReason.STRUCTURE);
						if (mob != null) {
							mob.snapTo(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, (float) (shape.dice(k, 92, 0) * 360), 0);
							mob.finalizeSpawn(level, level.getCurrentDifficultyAt(feet), EntitySpawnReason.STRUCTURE, null);
							mob.setPersistenceRequired();
							level.addFreshEntityWithPassengers(mob);
						}
					}
				}
			}
		}
	}
}
