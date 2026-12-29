// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.MapCodec;
import dev.easter.Easter;
import dev.easter.gift.HollowEggBlockEntity;
import dev.easter.mixin.client.SpecialModelRenderersAccessor;
import dev.easter.registry.ModItems;
import java.util.function.Consumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

/** A big foil egg, tied with a ribbon once there's something in it, with the cracks it's been given. */
final class HollowEggRenderer implements BlockEntityRenderer<HollowEggBlockEntity, HollowEggRenderer.State> {
	private static final int HIGH = 14, RIBBON = 0xFFFFFF, CRACK = 0x3A2015;
	private static final float WIDE = 5;

	record Look(int foil, boolean full, int cracks) {}

	static final class State extends BlockEntityRenderState {
		Look look = new Look(ModItems.FOILS[0], false, 0);
	}

	/** How wide the egg is this far up, in pixels from the middle. */
	private static float wide(float y) {
		float up = y < 5.5F ? (y - 5.5F) / 5.9F : (y - 5.5F) / 8.9F;
		return WIDE * (float) Math.sqrt(Math.max(0, 1 - up * up));
	}

	private static void draw(Boxes b, Look look) {
		for (int y = 0; y < HIGH; y++) {
			float r = wide(y + 0.5F);
			b.colour(y == 3 || y == 8 ? lighter(look.foil) : look.foil).round(0, 0, r, y, y + 1);
			if (look.full) {
				b.colour(RIBBON).box(-0.7F, y, -r - 0.15F, 0.7F, y + 1, r + 0.15F).box(-r - 0.15F, y, -0.7F, r + 0.15F, y + 1, 0.7F);
			}
			// A zigzag down each side from the top, further with each tap.
			if (y >= HIGH - 2 - look.cracks * 4 && look.cracks > 0) {
				float x = (y % 4 < 2 ? y % 4 : 4 - y % 4) - 1 + 1.6F, out = r + 0.2F;
				b.colour(CRACK).box(x - 0.6F, y, -out, x + 0.6F, y + 1, out).box(-out, y, x - 0.6F, out, y + 1, x + 0.6F);
			}
		}
		if (look.full) {
			b.colour(RIBBON).box(-0.8F, HIGH, -0.8F, 0.8F, HIGH + 1.2F, 0.8F).box(-3.4F, HIGH, -0.6F, -0.8F, HIGH + 1.8F, 0.6F).box(0.8F, HIGH, -0.6F, 3.4F, HIGH + 1.8F, 0.6F);
		}
	}

	private static int lighter(int rgb) {
		int out = 0;
		for (int s = 0; s <= 16; s += 8) {
			int c = rgb >> s & 255;
			out |= c + (255 - c) / 2 << s;
		}
		return out;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(HollowEggBlockEntity be, State s, float partialTick, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
		BlockEntityRenderState.extractBase(be, s, crumbling);
		s.look = new Look(be.foil(), be.full(), be.cracks());
	}

	@Override
	public void submit(State s, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		submit(pose, collector, s.lightCoords, s.look, 0);
	}

	private static void submit(PoseStack pose, SubmitNodeCollector collector, int light, Look look, float up) {
		pose.pushPose();
		pose.translate(0.5F, up, 0.5F);
		pose.scale(1 / 16F, 1 / 16F, 1 / 16F);
		collector.submitCustomGeometry(pose, RenderTypes.entityCutout(FactoryRenderer.WHITE), (p, to) -> draw(new Boxes(p, to, light), look));
		pose.popPose();
	}

	record AsItem() implements SpecialModelRenderer<Look> {
		record Unbaked() implements SpecialModelRenderer.Unbaked<Look> {
			static final MapCodec<Unbaked> CODEC = MapCodec.unit(new Unbaked());

			@Override
			public SpecialModelRenderer<Look> bake(BakingContext context) {
				return new AsItem();
			}

			@Override
			public MapCodec<Unbaked> type() {
				return CODEC;
			}
		}

		static void register() {
			SpecialModelRenderersAccessor.easter$idMapper().put(Easter.id("hollow_egg"), Unbaked.CODEC);
		}

		@Override
		public Look extractArgument(ItemStack stack) {
			return new Look(DyedItemColor.getOrDefault(stack, ModItems.FOILS[0]) & 0xFFFFFF, stack.has(ModItems.EGG_GIFT), 0);
		}

		@Override
		public void submit(@Nullable Look look, PoseStack pose, SubmitNodeCollector collector, int light, int overlay, boolean foil, int outline) {
			if (look != null) {
				HollowEggRenderer.submit(pose, collector, light, look, 0.5F - (HIGH + 1) / 32F);
			}
		}

		@Override
		public void getExtents(Consumer<Vector3fc> out) {
			for (int i = 0; i < 8; i++) {
				out.accept(new Vector3f(0.5F + ((i & 1) * 2 - 1) * WIDE / 16, 0.5F + ((i >> 1 & 1) * 2 - 1) * 0.5F, 0.5F + ((i >> 2) * 2 - 1) * WIDE / 16));
			}
		}
	}
}
