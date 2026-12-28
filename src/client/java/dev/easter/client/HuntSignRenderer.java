// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.easter.hunt.HuntScores;
import dev.easter.hunt.HuntSignBlock;
import dev.easter.hunt.HuntSignBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Writes on the hunt sign: how many eggs are hidden; then the time left and who's ahead; then who won. */
final class HuntSignRenderer implements BlockEntityRenderer<HuntSignBlockEntity, HuntSignRenderer.State> {
	/** The paper's size, in the font's pixels, at this scale. */
	private static final float SCALE = 0.0105F, WIDE = 74;
	private static final int LISTED = 3, INK = 0xFF4A3B52, PINK = 0xFFC2336B, GOLD = 0xFF9A6200, RED = 0xFFC22A2A;

	private record Line(FormattedCharSequence text, int colour, float width) {}

	static final class State extends BlockEntityRenderState {
		final List<Line> lines = new ArrayList<>();
		float turn;
	}

	private final Font font;

	HuntSignRenderer(BlockEntityRendererProvider.Context context) {
		font = context.font();
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	private void line(State s, Component text, int colour) {
		FormattedCharSequence line = text.getVisualOrderText();
		s.lines.add(new Line(line, colour, font.width(line)));
	}

	@Override
	public void extractRenderState(HuntSignBlockEntity be, State s, float partialTick, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
		BlockEntityRenderState.extractBase(be, s, crumbling);
		s.turn = -be.getBlockState().getValue(HuntSignBlock.FACING).toYRot();
		s.lines.clear();
		int left = be.left();
		if (be.phase() == HuntSignBlockEntity.Phase.HIDING) {
			line(s, Component.translatable("sign.easter.hunt.title"), PINK);
			line(s, Component.translatable("sign.easter.hunt.hidden", left), INK);
			line(s, Component.translatable("sign.easter.hunt.minutes", be.minutes()), INK);
			return;
		}
		boolean on = be.phase() == HuntSignBlockEntity.Phase.ON;
		if (on) {
			int seconds = be.secondsLeft();
			line(s, Component.literal(HuntSignBlockEntity.clock(seconds)), seconds <= 10 ? RED : PINK);
		} else {
			line(s, Component.translatable("sign.easter.hunt.over"), PINK);
		}
		HuntScores scores = be.scores();
		line(s, Component.translatable("sign.easter.hunt.found", scores.total(), scores.total() + left), INK);
		for (int i = 0; i < Math.min(LISTED, scores.list().size()); i++) {
			HuntScores.Score score = scores.list().get(i);
			line(s, Component.translatable("sign.easter.hunt.place", scores.place(i), score.name(), score.eggs()), scores.place(i) == 1 ? GOLD : INK);
		}
	}

	@Override
	public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
		pose.pushPose();
		pose.translate(0.5F, 10 / 16F, 0.5F);
		pose.rotateDegrees(Axis.YP, s.turn);
		pose.translate(0, 0, 1 / 16F + 0.003F);
		float y = -s.lines.size() * 5.5F + 1;
		for (Line line : s.lines) {
			float fit = SCALE * Math.min(1, WIDE / Math.max(1, line.width));
			pose.pushPose();
			pose.translate(0, -(y + 4) * SCALE, 0);
			pose.scale(fit, -fit, fit);
			out.submitText(pose, -line.width / 2, -4, line.text, false, Font.DisplayMode.POLYGON_OFFSET, s.lightCoords, line.colour, 0, 0);
			pose.popPose();
			y += 11;
		}
		pose.popPose();
	}
}
