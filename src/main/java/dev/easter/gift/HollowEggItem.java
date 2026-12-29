// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.gift;

import dev.easter.registry.ModItems;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

/** Says that there's something inside, and who from, but not what. */
public class HollowEggItem extends BlockItem {
	public HollowEggItem(Block block, Properties props) {
		super(block, props);
	}

	@Override
	public boolean canFitInsideContainerItems() {
		return false;
	}

	/** Burnt or blown up: what was inside is left. */
	@Override
	public void onDestroyed(ItemEntity entity) {
		EggGift gift = entity.getItem().get(ModItems.EGG_GIFT);
		if (gift != null) {
			ItemUtils.onContainerDestroyed(entity, Stream.of(gift.thing().create()));
		}
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
		EggGift gift = stack.get(ModItems.EGG_GIFT);
		if (gift == null) {
			lines.accept(Component.translatable("item.easter.hollow_egg.empty").withStyle(ChatFormatting.GRAY));
			return;
		}
		lines.accept(Component.translatable("item.easter.hollow_egg.full").withStyle(ChatFormatting.LIGHT_PURPLE));
		if (!gift.from().isEmpty()) {
			lines.accept(Component.translatable("item.easter.hollow_egg.from", gift.from()).withStyle(ChatFormatting.GRAY));
		}
	}
}
