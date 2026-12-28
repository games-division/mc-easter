// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.mixin.client;

import dev.easter.registry.ModFluids;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.environment.WaterFogEnvironment;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Under chocolate it's brown, and you can't see far. */
@Mixin(WaterFogEnvironment.class)
abstract class WaterFogMixin {
	@Unique
	private static boolean easter$chocolate(ClientLevel level, Camera camera) {
		return level.getFluidState(camera.blockPosition()).getType().isSame(ModFluids.CHOCOLATE);
	}

	@Inject(method = "getBaseColor", at = @At("HEAD"), cancellable = true)
	private void easter$brown(ClientLevel level, Camera camera, int renderDistance, float partialTick, CallbackInfoReturnable<Vector3fc> info) {
		if (easter$chocolate(level, camera)) {
			info.setReturnValue(new Vector3f(0.36F, 0.19F, 0.1F));
		}
	}

	@Inject(method = "setupFog", at = @At("TAIL"))
	private void easter$thick(FogData fog, Camera camera, ClientLevel level, float distance, DeltaTracker delta, CallbackInfo info) {
		if (easter$chocolate(level, camera)) {
			fog.environmentalStart = 0;
			fog.environmentalEnd = fog.skyEnd = fog.cloudEnd = 5;
		}
	}
}
