// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** Draws plain coloured boxes, in pixels, shaded by the game. */
final class Boxes {
	private final PoseStack.Pose pose;
	private final VertexConsumer to;
	private final int light;
	int colour = -1;

	Boxes(PoseStack.Pose pose, VertexConsumer to, int light) {
		this.pose = pose;
		this.to = to;
		this.light = light;
	}

	Boxes colour(int rgb) {
		colour = 0xFF000000 | rgb;
		return this;
	}

	private void v(float x, float y, float z, float nx, float ny, float nz) {
		to.addVertex(pose, x, y, z).setColor(colour).setUv(0.5F, 0.5F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
	}

	Boxes box(float x0, float y0, float z0, float x1, float y1, float z1) {
		v(x0, y1, z1, 0, 0, 1);
		v(x0, y0, z1, 0, 0, 1);
		v(x1, y0, z1, 0, 0, 1);
		v(x1, y1, z1, 0, 0, 1);
		v(x1, y1, z0, 0, 0, -1);
		v(x1, y0, z0, 0, 0, -1);
		v(x0, y0, z0, 0, 0, -1);
		v(x0, y1, z0, 0, 0, -1);
		v(x0, y1, z0, -1, 0, 0);
		v(x0, y0, z0, -1, 0, 0);
		v(x0, y0, z1, -1, 0, 0);
		v(x0, y1, z1, -1, 0, 0);
		v(x1, y1, z1, 1, 0, 0);
		v(x1, y0, z1, 1, 0, 0);
		v(x1, y0, z0, 1, 0, 0);
		v(x1, y1, z0, 1, 0, 0);
		v(x0, y1, z0, 0, 1, 0);
		v(x0, y1, z1, 0, 1, 0);
		v(x1, y1, z1, 0, 1, 0);
		v(x1, y1, z0, 0, 1, 0);
		v(x0, y0, z1, 0, -1, 0);
		v(x0, y0, z0, 0, -1, 0);
		v(x1, y0, z0, 0, -1, 0);
		v(x1, y0, z1, 0, -1, 0);
		return this;
	}

	/** A box about an upright line, its corners taken off so that it looks round. */
	Boxes round(float x, float z, float r, float y0, float y1) {
		float in = r * 0.62F;
		return box(x - r, y0, z - in, x + r, y1, z + in).box(x - in, y0 + 0.01F, z - r, x + in, y1 - 0.01F, z + r);
	}
}
