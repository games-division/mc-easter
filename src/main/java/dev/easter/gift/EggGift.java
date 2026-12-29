// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.gift;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;

/** What's hidden in a hollow egg, and who put it there. */
public record EggGift(ItemStackTemplate thing, String from) {
	public static final Codec<EggGift> CODEC = RecordCodecBuilder.create(i -> i.group(ItemStackTemplate.CODEC.fieldOf("thing").forGetter(EggGift::thing),
			Codec.string(0, 64).optionalFieldOf("from", "").forGetter(EggGift::from)).apply(i, EggGift::new));
	public static final StreamCodec<RegistryFriendlyByteBuf, EggGift> STREAM_CODEC = StreamCodec.composite(ItemStackTemplate.STREAM_CODEC, EggGift::thing,
			ByteBufCodecs.stringUtf8(64), EggGift::from, EggGift::new);

	/** Anything but what can't go in a shulker box, so there are never eggs in eggs without end. */
	public static boolean fits(ItemStack stack) {
		return !stack.isEmpty() && stack.getItem().canFitInsideContainerItems();
	}
}
