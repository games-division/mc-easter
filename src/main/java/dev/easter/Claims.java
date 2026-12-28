// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/** Respect for other mods' land claims (as in Christmas Eaves). */
public final class Claims {
	private Claims() {}

	/** May this player change what's here? Asked as if they were breaking air, which every claim mod answers. */
	public static boolean mayBuild(Player player, Level level, BlockPos pos) {
		return level.mayInteract(player, pos)
				&& (level.isClientSide() || PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(level, player, pos, Blocks.AIR.defaultBlockState(), null));
	}
}
