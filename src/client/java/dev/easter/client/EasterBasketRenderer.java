// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.easter.bunny.EasterBasketBlockEntity;
import dev.easter.paint.EggArt;
import dev.easter.registry.ModItems;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The eggs in a basket, in their own foils, and the carrot left for the Easter Bunny. */
final class EasterBasketRenderer implements BlockEntityRenderer<EasterBasketBlockEntity, EasterBasketRenderer.State> {
	/** Where each egg sits, in pixels from the middle, and how far up. */
	private static final float[][] SEATS = {{-2.4F, 2.5F, 2}, {2.4F, 2.5F, -2.2F}, {-2.3F, 2.5F, -2.4F}, {2.3F, 2.5F, 2.4F}, {0, 4.8F, 0.2F}, {-3.2F, 4.4F, 0}, {3.2F, 4.4F, 0}, {0, 4.4F, 3.3F}, {0, 4.4F, -3.3F}};

	static final class State extends BlockEntityRenderState {
		List<ItemStack> eggs = List.of();
		boolean carrot;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(EasterBasketBlockEntity be, State s, float partialTick, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
		BlockEntityRenderState.extractBase(be, s, crumbling);
		s.carrot = be.carrot();
		s.eggs = List.copyOf(be.things().subList(0, Math.min(SEATS.length, be.things().size())));
	}

	/** The colour to draw an egg. */
	static int colour(ItemStack stack) {
		return stack.has(DataComponents.DYED_COLOR) ? stack.get(DataComponents.DYED_COLOR).rgb() : stack.is(ModItems.GOLDEN_EGG) ? 0xFFC21A : 0x9BD67A;
	}

	@Override
	public void submit(State s, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		int light = s.lightCoords;
		for (int i = 0; i < s.eggs.size(); i++) {
			int foil = colour(s.eggs.get(i));
			EggArt art = s.eggs.get(i).get(ModItems.EGG_ART);
			pose.pushPose();
			pose.translate(0.5F + SEATS[i][0] / 16, SEATS[i][1] / 16, 0.5F + SEATS[i][2] / 16);
			pose.scale(1 / 22F, 1 / 22F, 1 / 22F);
			pose.rotateDegrees(Axis.YP, i * 70);
			pose.rotateDegrees(Axis.ZP, 12);
			if (art != null) {
				pose.scale(0.85F, 0.85F, 0.85F);
				EggMesh.submit(pose, collector, light, art);
			} else {
				collector.submitCustomGeometry(pose, RenderTypes.entityCutout(FactoryRenderer.WHITE), (p, to) ->
						FactoryRenderer.egg(new Boxes(p, to, light), foil).colour(0xFFFFFF).round(0, 0, 3.35F, 2.2F, 3.2F));
			}
			pose.popPose();
		}
		if (s.carrot) {
			pose.pushPose();
			pose.translate(0.5F, 6.5F / 16, 0.5F);
			pose.scale(1 / 16F, 1 / 16F, 1 / 16F);
			pose.rotateDegrees(Axis.YP, 35);
			pose.rotateDegrees(Axis.ZP, 78);
			collector.submitCustomGeometry(pose, RenderTypes.entityCutout(FactoryRenderer.WHITE), (p, to) ->
					new Boxes(p, to, light).colour(0xFF8E24).round(0, 0, 1.6F, -1, 3).round(0, 0, 1.2F, -3.5F, -1).round(0, 0, 0.7F, -5.5F, -3.5F)
							.colour(0x57A639).box(-0.4F, 3, -0.4F, 0.4F, 6, 0.4F).box(-1.4F, 3, -0.3F, -0.7F, 5.2F, 0.3F).box(0.7F, 3, -0.3F, 1.4F, 5.2F, 0.3F));
			pose.popPose();
		}
	}
}
