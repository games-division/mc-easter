// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.mixin;

import dev.easter.Easter;
import dev.easter.warren.Warren;
import java.util.concurrent.CompletableFuture;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The Warren's biome isn't on the world's own map of biomes (there'd be some everywhere): it goes where a Warren is. */
@Mixin(ChunkGenerator.class)
abstract class ChunkGeneratorMixin {
	@Inject(method = "createBiomes", at = @At("RETURN"), cancellable = true)
	private void easter$warren(RandomState randomState, Blender blender, StructureManager structures, ChunkAccess chunk,
			CallbackInfoReturnable<CompletableFuture<ChunkAccess>> info) {
		info.setReturnValue(info.getReturnValue().thenApply(done -> {
			try {
				Warren.fillBiome(structures, done);
			} catch (RuntimeException e) { // the game says nothing about these, and waits for the chunk for ever
				Easter.LOG.error("No Warren biome in chunk {}", done.getPos(), e);
			}
			return done;
		}));
	}
}
