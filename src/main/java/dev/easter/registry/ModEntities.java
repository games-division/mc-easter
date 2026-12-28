// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.registry;

import dev.easter.Easter;
import dev.easter.bunny.EasterBunny;
import dev.easter.factory.WorkerRabbit;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class ModEntities {
	private ModEntities() {}

	private static final ResourceKey<EntityType<?>> WORKER_RABBIT_KEY = ResourceKey.create(Registries.ENTITY_TYPE, Easter.id("worker_rabbit"));
	public static final EntityType<WorkerRabbit> WORKER_RABBIT = Registry.register(BuiltInRegistries.ENTITY_TYPE, WORKER_RABBIT_KEY,
			EntityType.Builder.<WorkerRabbit>of(WorkerRabbit::new, MobCategory.MISC).noLootTable().sized(0.6F, 1.5F).eyeHeight(1.2F)
					.clientTrackingRange(6).build(WORKER_RABBIT_KEY));

	private static final ResourceKey<EntityType<?>> EASTER_BUNNY_KEY = ResourceKey.create(Registries.ENTITY_TYPE, Easter.id("easter_bunny"));
	public static final EntityType<EasterBunny> EASTER_BUNNY = Registry.register(BuiltInRegistries.ENTITY_TYPE, EASTER_BUNNY_KEY,
			EntityType.Builder.<EasterBunny>of(EasterBunny::new, MobCategory.MISC).noLootTable().sized(0.6F, 1.9F).eyeHeight(1.6F)
					.clientTrackingRange(8).build(EASTER_BUNNY_KEY));

	public static void init() {
		FabricDefaultAttributeRegistry.register(EASTER_BUNNY, EasterBunny.createAttributes());
		FabricDefaultAttributeRegistry.register(WORKER_RABBIT, WorkerRabbit.createAttributes());
	}
}
