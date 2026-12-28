// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.calendar;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;

/** Good Friday's fish (DESIGN section 6). */
public final class GoodFriday {
	private GoodFriday() {}

	/** How filling this is today: twice as much if it's fish and it's Good Friday. The server decides, and tells the player's game. */
	public static FoodProperties filling(FoodProperties food, ItemStack stack, LivingEntity eater) {
		if (!(eater instanceof ServerPlayer player) || EasterDate.day() != EasterDate.Day.FRIDAY || !stack.is(ItemTags.FISHES)) {
			return food;
		}
		player.sendOverlayMessage(Component.translatable("message.easter.fish"));
		return twice(food);
	}

	static FoodProperties twice(FoodProperties food) {
		return new FoodProperties(food.nutrition() * 2, food.saturation() * 2, food.canAlwaysEat());
	}
}
