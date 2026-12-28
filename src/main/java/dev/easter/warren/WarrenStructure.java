// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.warren;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import org.jspecify.annotations.Nullable;

/** The Easter Bunny's home (DESIGN section 4). The mound is in the middle of the chunk it starts in. */
public class WarrenStructure extends Structure {
	public static final MapCodec<WarrenStructure> CODEC = simpleCodec(WarrenStructure::new);
	/** The most the ground may rise or fall under the mound. */
	private static final int SLOPE = 7;
	/** From the mound's ground to the cavern's floor, if nothing's in the way; and at the most, to keep the path easy. */
	private static final int DEEP = 100, DEEPEST = 125;
	/** The least ground there has to be over the cavern and the path. */
	private static final int COVER = 12, PATH_COVER = 2;
	private static final int LOWEST_FLOOR = -50;

	public WarrenStructure(StructureSettings settings) {
		super(settings);
	}

	@Override
	protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
		if (!context.couldValidBiomeExistOnTopOfChunkCenter()) {
			return Optional.empty();
		}
		BlockPos middle = new BlockPos(context.chunkPos().getMiddleBlockX(), 0, context.chunkPos().getMiddleBlockZ());
		int[] heights = new int[9];
		for (int i = 0; i < 9; i++) {
			int x = middle.getX() + (i % 3 - 1) * 10, z = middle.getZ() + (i / 3 - 1) * 10;
			heights[i] = ground(context, x, z);
			if (context.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState()) < heights[i]) {
				return Optional.empty(); // water
			}
		}
		java.util.Arrays.sort(heights);
		int surface = heights[4];
		if (heights[8] - heights[0] > SLOPE) {
			return Optional.empty();
		}
		long seed = context.random().nextLong();
		// Whichever way round there's room for it.
		int turn = context.random().nextInt(8);
		for (int i = 0; i < 8; i++) {
			WarrenPiece piece = fit(context, middle.atY(surface), (turn + i * 3) % 8, seed);
			if (piece != null) {
				return Optional.of(new GenerationStub(middle.atY(surface), pieces -> pieces.addPiece(piece)));
			}
		}
		return Optional.empty();
	}

	/** The whole of it turned this way, if there's enough ground over the cavern and the path. */
	private static @Nullable WarrenPiece fit(GenerationContext context, BlockPos mound, int turn, long seed) {
		// Level ground to the door.
		for (int x = WarrenShape.DOOR - 9; x <= WarrenShape.DOOR; x += 3) {
			BlockPos at = WarrenPiece.out(mound, turn, x, 0);
			if (Math.abs(ground(context, at.getX(), at.getZ()) - mound.getY()) > 1) {
				return null;
			}
		}
		int lowest = Integer.MAX_VALUE;
		for (int i = 0; i < 9; i++) {
			BlockPos at = WarrenPiece.out(mound, turn, WarrenShape.MIDDLE + (i % 3 - 1) * 48, (i / 3 - 1) * 34);
			lowest = Math.min(lowest, bed(context, at.getX(), at.getZ()));
		}
		int floor = Math.max(LOWEST_FLOOR, Math.min(mound.getY() - DEEP, lowest - WarrenShape.HIGH - COVER));
		if (lowest < floor + WarrenShape.HIGH + COVER || mound.getY() - floor > DEEPEST) {
			return null;
		}
		for (int i = 0; i < 9; i++) {
			BlockPos at = WarrenPiece.out(mound, turn, WarrenShape.STORE_X + (i % 3 - 1) * 28, WarrenShape.STORE_Z + (i / 3 - 1) * 18);
			if (bed(context, at.getX(), at.getZ()) < floor + WarrenShape.STORE_HIGH + COVER) {
				return null;
			}
		}
		WarrenPiece piece = new WarrenPiece(mound, floor, turn, seed);
		WarrenShape shape = piece.shape();
		for (int i = 0; i < shape.path.size() && shape.path.get(i).s() < shape.length(); i += 16) {
			WarrenShape.Sample p = shape.path.get(i);
			int x = (int) p.x(), z = (int) p.z();
			BlockPos at = WarrenPiece.out(mound, turn, x, z);
			if (x > WarrenShape.DOOR + 4 && shape.mound(x, z, bed(context, at.getX(), at.getZ())) < p.y() + 6 + PATH_COVER) {
				return null;
			}
		}
		return piece;
	}

	private static int ground(GenerationContext context, int x, int z) {
		return context.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(), context.randomState());
	}

	/** The solid ground, under any water. */
	private static int bed(GenerationContext context, int x, int z) {
		return context.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
	}

	@Override
	public StructureType<?> type() {
		return Warren.STRUCTURE;
	}
}
