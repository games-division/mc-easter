// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.paint;

import dev.easter.registry.ModItems;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

public class HandPaintedEggItem extends BlockItem {
	public HandPaintedEggItem(Block block, Properties props) {
		super(block, props);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
		EggArt art = stack.get(ModItems.EGG_ART);
		if (art != null && !art.painter().isEmpty()) {
			lines.accept(Component.translatable("item.easter.hand_painted_egg.by", art.painter()).withStyle(ChatFormatting.GRAY));
		}
	}
}
