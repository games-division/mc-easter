// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.warren;

import dev.easter.Easter;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;

/** The Easter Bunny's home: what has to be registered, and its biome. */
public final class Warren {
	private Warren() {}

	public static final StructureType<WarrenStructure> STRUCTURE =
			Registry.register(BuiltInRegistries.STRUCTURE_TYPE, Easter.id("warren"), () -> WarrenStructure.CODEC);
	public static final StructurePieceType PIECE = Registry.register(BuiltInRegistries.STRUCTURE_PIECE, Easter.id("warren"),
			(StructurePieceType) (context, tag) -> new WarrenPiece(tag));
	public static final ResourceKey<Biome> BIOME = ResourceKey.create(Registries.BIOME, Easter.id("warren"));

	/**
	 * Gives the Warren its own biome in this chunk. Done as soon as the chunk has its biomes and before it has any ground,
	 * so that no lava lakes, springs or ores of the biomes round it are ever put in there.
	 */
	public static void fillBiome(StructureManager structures, ChunkAccess chunk) {
		List<StructureStart> starts = structures.startsForStructure(chunk.getPos().x(), chunk.getPos().z(), structure -> structure instanceof WarrenStructure);
		if (starts.isEmpty()) {
			return;
		}
		Holder<Biome> warren = structures.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(BIOME);
		List<WarrenPiece> pieces = starts.stream().flatMap(start -> start.getPieces().stream()).filter(WarrenPiece.class::isInstance).map(WarrenPiece.class::cast).toList();
		chunk.fillBiomesFromNoise((x, y, z) -> {
			for (WarrenPiece piece : pieces) {
				if (piece.inBiome(QuartPos.toBlock(x) + 2, QuartPos.toBlock(y) + 2, QuartPos.toBlock(z) + 2)) {
					return warren;
				}
			}
			// Not chunk.getNoiseBiome, which won't answer until this step is over.
			return chunk.getSection(chunk.getSectionIndex(QuartPos.toBlock(y))).getNoiseBiome(x & 3, y & 3, z & 3);
		});
	}

	public static void init() {}
}
