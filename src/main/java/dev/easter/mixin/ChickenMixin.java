// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.mixin;

import dev.easter.bunny.EasterChicks;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** What chicks do at Easter: see {@link EasterChicks}. */
@Mixin(Chicken.class)
abstract class ChickenMixin {
	@Inject(method = "registerGoals", at = @At("TAIL"))
	private void easter$chicks(CallbackInfo info) {
		GoalSelector goals = ((MobAccessor) this).easter$goals();
		EasterChicks.teach((Chicken) (Object) this, goals);
	}
}
