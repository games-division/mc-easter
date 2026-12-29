// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.registry;

import dev.easter.Easter;
import dev.easter.gift.EggGift;
import dev.easter.paint.EggArt;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;

public final class ModItems {
	private ModItems() {}

	/** The foils eggs come in. The same as in tools/build_data.py. */
	public static final int[] FOILS = {0xF78FB3, 0xFFD95A, 0x7EC8F5, 0x8FDB7A, 0xB99AF0, 0xFFA95E};

	/** What's painted on a hand-painted egg. */
	public static final DataComponentType<EggArt> EGG_ART = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Easter.id("egg_art"),
			DataComponentType.<EggArt>builder().persistent(EggArt.CODEC).networkSynchronized(EggArt.STREAM_CODEC).build());

	/** What's hidden in a hollow egg. */
	public static final DataComponentType<EggGift> EGG_GIFT = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Easter.id("egg_gift"),
			DataComponentType.<EggGift>builder().persistent(EggGift.CODEC).networkSynchronized(EggGift.STREAM_CODEC).build());

	/** As a cookie, but can be eaten on a full stomach. */
	private static final FoodProperties EGG_FOOD = new FoodProperties.Builder().nutrition(2).saturationModifier(0.1F).alwaysEdible().build();
	/** Each chocolate gives its power for a while. */
	public static final Item MILK_EGG = egg("milk_chocolate_egg", MobEffects.SPEED, 60);
	public static final Item DARK_EGG = egg("dark_chocolate_egg", MobEffects.HASTE, 60);
	public static final Item WHITE_EGG = egg("white_chocolate_egg", MobEffects.JUMP_BOOST, 60);
	public static final List<Item> CHOCOLATE_EGGS = List.of(MILK_EGG, DARK_EGG, WHITE_EGG);

	private static Item egg(String name, Holder<MobEffect> power, int seconds) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Easter.id(name));
		return Registry.register(BuiltInRegistries.ITEM, key, new Item(new Item.Properties().setId(key).food(EGG_FOOD, Consumables.defaultFood()
				.onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(power, seconds * 20))).build())));
	}

	/** Small enough to eat in half the time: what a chick scratches up at Easter. */
	public static final Item MINI_EGG = register("mini_egg", props -> new Item(props.food(
			new FoodProperties.Builder().nutrition(1).saturationModifier(0.1F).alwaysEdible().build(), Consumables.defaultFood().consumeSeconds(0.8F).build())));

	/** Twice as filling on Good Friday (see GoodFriday). */
	public static final Item HOT_CROSS_BUN = register("hot_cross_bun", props -> new Item(props.food(
			new FoodProperties.Builder().nutrition(4).saturationModifier(0.6F).build())));

	/** Treasure: from the caves off the Warren, and from the Easter Bunny in thanks for a carrot. */
	public static final Item GOLDEN_EGG = register("golden_egg", props -> new Item(props.rarity(Rarity.RARE)
			.food(new FoodProperties.Builder().nutrition(6).saturationModifier(1).alwaysEdible().build(), Consumables.defaultFood()
					.onConsume(new ApplyStatusEffectsConsumeEffect(List.of(new MobEffectInstance(MobEffects.ABSORPTION, 2400, 1),
							new MobEffectInstance(MobEffects.REGENERATION, 200, 1), new MobEffectInstance(MobEffects.LUCK, 6000)))).build())));
	public static final Item CHOCOLATE_BUCKET = register("chocolate_bucket", props -> new BucketItem(ModFluids.CHOCOLATE, props.craftRemainder(Items.BUCKET).stacksTo(1)));

	private static Item register(String name, Function<Item.Properties, Item> factory) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Easter.id(name));
		return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(new Item.Properties().setId(key)));
	}

	/** Eggs in one of the {@link #FOILS}. */
	public static ItemStack wrapped(Item egg, int foil, int count) {
		ItemStack stack = new ItemStack(egg, count);
		stack.set(DataComponents.DYED_COLOR, new DyedItemColor(FOILS[Math.floorMod(foil, FOILS.length)]));
		return stack;
	}

	public static void init() {}
}
