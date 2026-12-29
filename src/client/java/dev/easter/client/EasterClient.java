// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.client;

import dev.easter.Easter;
import dev.easter.calendar.EasterDate;
import dev.easter.calendar.MoodPayload;
import dev.easter.hunt.HuntSignBlock;
import dev.easter.paint.PaintJarsBlock;
import dev.easter.registry.ModBlockEntities;
import dev.easter.registry.ModEntities;
import dev.easter.registry.ModFluids;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderingRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;

public class EasterClient implements ClientModInitializer {
	/** How busy the factory is, as the server last said. */
	static volatile EasterDate.Mood mood = EasterDate.Mood.STEADY;

	@Override
	public void onInitializeClient() {
		ClientPlayNetworking.registerGlobalReceiver(MoodPayload.TYPE, (payload, context) ->
				mood = EasterDate.Mood.values()[Math.floorMod(payload.mood(), EasterDate.Mood.values().length)]);
		BlockEntityRendererRegistry.register(ModBlockEntities.FACTORY, context -> new FactoryRenderer());
		BlockEntityRendererRegistry.register(ModBlockEntities.HIDDEN_EGG, context -> new HiddenEggRenderer());
		BlockEntityRendererRegistry.register(ModBlockEntities.EASTER_BASKET, context -> new EasterBasketRenderer());
		BlockEntityRendererRegistry.register(ModBlockEntities.HUNT_SIGN, HuntSignRenderer::new);
		HuntSignBlock.screen = HuntScreen::open;
		BlockEntityRendererRegistry.register(ModBlockEntities.HAND_PAINTED_EGG, context -> new HandPaintedEggRenderer());
		HandPaintedEggRenderer.AsItem.register();
		BlockEntityRendererRegistry.register(ModBlockEntities.HOLLOW_EGG, context -> new HollowEggRenderer());
		HollowEggRenderer.AsItem.register();
		PaintJarsBlock.screen = PaintScreen::open;
		FluidRenderingRegistry.register(ModFluids.CHOCOLATE, ModFluids.FLOWING_CHOCOLATE, new FluidModel.Unbaked(
				new Material(Easter.id("block/chocolate_still")), new Material(Easter.id("block/chocolate_flow")), null, null));
		ModelLayerRegistry.registerModelLayer(EasterBunnyModel.LAYER, EasterBunnyModel::create);
		EntityRendererRegistry.register(ModEntities.EASTER_BUNNY, EasterBunnyRenderer::new);
		ModelLayerRegistry.registerModelLayer(WorkerRabbitModel.LAYER, WorkerRabbitModel::create);
		EntityRendererRegistry.register(ModEntities.WORKER_RABBIT, WorkerRabbitRenderer::new);
	}
}
