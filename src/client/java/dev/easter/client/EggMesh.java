// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.easter.paint.EggArt;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** A painted egg, in pixels, standing on the origin with its front to +Z: a face for each cell of the painting. */
final class EggMesh {
	private EggMesh() {}

	static final float HIGH = 10.4F, WIDE = 3.9F;
	/** The edges of the rows, from the top: how high, how far out, and which way the shell faces there. */
	private static final float[] Y = new float[EggArt.DOWN + 1], R = new float[EggArt.DOWN + 1];
	private static final float[] SIN = new float[EggArt.ROUND + 1], COS = new float[EggArt.ROUND + 1];

	static {
		for (int i = 0; i <= EggArt.DOWN; i++) {
			double a = Math.PI * i / EggArt.DOWN;
			Y[i] = (float) (HIGH / 2 * (1 + Math.cos(a)));
			R[i] = (float) (WIDE * Math.sin(a) * (1 - 0.14 * Math.cos(a))); // broader below
		}
		for (int i = 0; i <= EggArt.ROUND; i++) {
			double a = 2 * Math.PI * (i - EggArt.ROUND / 2) / EggArt.ROUND;
			SIN[i] = (float) Math.sin(a);
			COS[i] = (float) Math.cos(a);
		}
	}

	/** How high the top of a row is and how far out, each from 0 to 1. */
	static float high(int row) {
		return Y[row] / HIGH;
	}

	static float out(int row) {
		return R[row] / WIDE;
	}

	static void submit(PoseStack pose, SubmitNodeCollector collector, int light, EggArt art) {
		collector.submitCustomGeometry(pose, RenderTypes.entityCutout(FactoryRenderer.WHITE), (p, to) -> draw(p, to, light, art));
	}

	private static void draw(PoseStack.Pose pose, VertexConsumer to, int light, EggArt art) {
		for (int down = 0; down < EggArt.DOWN; down++) {
			float up = R[down + 1] - R[down], side = Y[down] - Y[down + 1], length = (float) Math.hypot(up, side);
			for (int round = 0; round < EggArt.ROUND; round++) {
				int colour = 0xFF000000 | art.colour(round, down);
				float nx = (SIN[round] + SIN[round + 1]) / 2 * side / length, nz = (COS[round] + COS[round + 1]) / 2 * side / length, ny = up / length;
				v(pose, to, light, colour, round, down, nx, ny, nz);
				v(pose, to, light, colour, round, down + 1, nx, ny, nz);
				v(pose, to, light, colour, round + 1, down + 1, nx, ny, nz);
				v(pose, to, light, colour, round + 1, down, nx, ny, nz);
			}
		}
	}

	private static void v(PoseStack.Pose pose, VertexConsumer to, int light, int colour, int round, int down, float nx, float ny, float nz) {
		to.addVertex(pose, R[down] * SIN[round], Y[down], R[down] * COS[round]).setColor(colour).setUv(0.5F, 0.5F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
				.setNormal(pose, nx, ny, nz);
	}
}
