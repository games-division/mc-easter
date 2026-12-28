// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mojang.serialization.MapCodec;
import dev.easter.Easter;
import dev.easter.mixin.client.SpecialModelRenderersAccessor;
import dev.easter.paint.EggArt;
import dev.easter.paint.HandPaintedEggBlockEntity;
import dev.easter.registry.ModItems;
import java.util.function.Consumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

/** A painted egg standing in its cup (the cup's the block's model). */
final class HandPaintedEggRenderer implements BlockEntityRenderer<HandPaintedEggBlockEntity, HandPaintedEggRenderer.State> {
	static final class State extends BlockEntityRenderState {
		EggArt art = EggArt.BLANK;
		float turn;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(HandPaintedEggBlockEntity be, State s, float partialTick, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
		BlockEntityRenderState.extractBase(be, s, crumbling);
		s.art = be.art();
		s.turn = be.turn() * HandPaintedEggBlockEntity.STEP;
	}

	@Override
	public void submit(State s, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		pose.pushPose();
		pose.translate(0.5F, 2 / 16F, 0.5F);
		pose.scale(1 / 16F, 1 / 16F, 1 / 16F);
		pose.rotateDegrees(Axis.YP, s.turn);
		EggMesh.submit(pose, collector, s.lightCoords, s.art);
		pose.popPose();
	}

	/** The item: the egg alone. */
	record AsItem() implements SpecialModelRenderer<EggArt> {
		record Unbaked() implements SpecialModelRenderer.Unbaked<EggArt> {
			static final MapCodec<Unbaked> CODEC = MapCodec.unit(new Unbaked());

			@Override
			public SpecialModelRenderer<EggArt> bake(BakingContext context) {
				return new AsItem();
			}

			@Override
			public MapCodec<Unbaked> type() {
				return CODEC;
			}
		}

		static void register() {
			SpecialModelRenderersAccessor.easter$idMapper().put(Easter.id("hand_painted_egg"), Unbaked.CODEC);
		}

		@Override
		public EggArt extractArgument(ItemStack stack) {
			return stack.getOrDefault(ModItems.EGG_ART, EggArt.BLANK);
		}

		@Override
		public void submit(@Nullable EggArt art, PoseStack pose, SubmitNodeCollector collector, int light, int overlay, boolean foil, int outline) {
			pose.pushPose();
			pose.translate(0.5F, 0.5F - EggMesh.HIGH / 32, 0.5F);
			pose.scale(1 / 16F, 1 / 16F, 1 / 16F);
			EggMesh.submit(pose, collector, light, art == null ? EggArt.BLANK : art);
			pose.popPose();
		}

		@Override
		public void getExtents(Consumer<Vector3fc> out) {
			float r = EggMesh.WIDE / 16, h = EggMesh.HIGH / 32;
			for (int i = 0; i < 8; i++) {
				out.accept(new Vector3f(0.5F + ((i & 1) * 2 - 1) * r, 0.5F + ((i >> 1 & 1) * 2 - 1) * h, 0.5F + ((i >> 2) * 2 - 1) * r));
			}
		}
	}
}
