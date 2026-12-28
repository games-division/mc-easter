// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.easter.Easter;
import dev.easter.bunny.EasterBunny;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

final class EasterBunnyRenderer extends MobRenderer<EasterBunny, EasterBunnyModel.State, EasterBunnyModel> {
	private static final Identifier TEXTURE = Easter.id("textures/entity/easter_bunny.png");

	EasterBunnyRenderer(EntityRendererProvider.Context context) {
		super(context, new EasterBunnyModel(context.bakeLayer(EasterBunnyModel.LAYER)), 0.5F);
	}

	@Override
	protected void scale(EasterBunnyModel.State s, PoseStack pose) {
		pose.scale(1.2F, 1.2F, 1.2F);
	}

	@Override
	public Identifier getTextureLocation(EasterBunnyModel.State s) {
		return TEXTURE;
	}

	@Override
	public EasterBunnyModel.State createRenderState() {
		return new EasterBunnyModel.State();
	}

	@Override
	public void extractRenderState(EasterBunny bunny, EasterBunnyModel.State s, float partialTick) {
		super.extractRenderState(bunny, s, partialTick);
		s.wave = bunny.waveLeft(partialTick);
	}
}
