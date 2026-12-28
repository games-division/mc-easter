// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.easter.bunny.HiddenEggBlockEntity;
import dev.easter.paint.EggArt;
import dev.easter.registry.ModItems;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A hidden egg, leaning a little, each its own way, and the plant it's hidden in, if it is. */
final class HiddenEggRenderer implements BlockEntityRenderer<HiddenEggBlockEntity, HiddenEggRenderer.State> {
	static final class State extends BlockEntityRenderState {
		int foil;
		@Nullable EggArt art;
		float turn;
		@Nullable MovingBlockRenderState plant;
		Vec3 offset = Vec3.ZERO;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(HiddenEggBlockEntity be, State s, float partialTick, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
		BlockEntityRenderState.extractBase(be, s, crumbling);
		s.foil = EasterBasketRenderer.colour(be.egg());
		s.art = be.egg().get(ModItems.EGG_ART);
		s.turn = Math.floorMod(be.getBlockPos().hashCode() * 37, 360);
		s.plant = null;
		s.offset = Vec3.ZERO;
		if (be.plant() != null && be.getLevel() instanceof ClientLevel level) {
			BlockPos pos = be.getBlockPos();
			MovingBlockRenderState plant = new MovingBlockRenderState();
			plant.randomSeedPos = pos;
			plant.blockPos = pos;
			plant.blockState = be.plant();
			plant.biome = level.getBiome(pos);
			plant.cardinalLighting = level.cardinalLighting();
			plant.lightEngine = level.getLightEngine();
			s.plant = plant;
			s.offset = be.plant().getOffset(pos);
		}
	}

	@Override
	public void submit(State s, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		int light = s.lightCoords, foil = s.foil;
		pose.pushPose();
		float size = s.plant == null ? 1 / 16F : 1 / 23F; // small enough to be in among it
		pose.translate(0.5F + s.offset.x, 0, 0.5F + s.offset.z);
		pose.scale(size, size, size);
		pose.rotateDegrees(Axis.YP, s.turn);
		pose.rotateDegrees(Axis.ZP, 14);
		if (s.art != null) {
			pose.scale(0.85F, 0.85F, 0.85F);
			EggMesh.submit(pose, collector, light, s.art);
		} else {
			collector.submitCustomGeometry(pose, RenderTypes.entityCutout(FactoryRenderer.WHITE), (p, to) ->
					FactoryRenderer.egg(new Boxes(p, to, light), foil).colour(0xFFFFFF).round(0, 0, 3.35F, 2.2F, 3.2F).round(0, 0, 2.75F, 5, 5.5F));
		}
		pose.popPose();
		if (s.plant != null) {
			collector.submitMovingBlock(pose, s.plant, 0); // which moves it off centre itself
		}
	}
}
