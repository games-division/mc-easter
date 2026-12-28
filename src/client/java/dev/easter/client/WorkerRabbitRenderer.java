// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.easter.Easter;
import dev.easter.factory.WorkerRabbit;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

final class WorkerRabbitRenderer extends MobRenderer<WorkerRabbit, WorkerRabbitModel.State, WorkerRabbitModel> {
	private static final Identifier[] COATS = new Identifier[WorkerRabbit.COATS];
	static {
		for (int i = 0; i < COATS.length; i++) {
			COATS[i] = Easter.id("textures/entity/worker_rabbit_" + i + ".png");
		}
	}

	WorkerRabbitRenderer(EntityRendererProvider.Context context) {
		super(context, new WorkerRabbitModel(context.bakeLayer(WorkerRabbitModel.LAYER)), 0.4F);
	}

	@Override
	protected void scale(WorkerRabbitModel.State s, PoseStack pose) {
		pose.scale(1.4F, 1.4F, 1.4F);
	}

	@Override
	public Identifier getTextureLocation(WorkerRabbitModel.State s) {
		return COATS[s.coat];
	}

	@Override
	public WorkerRabbitModel.State createRenderState() {
		return new WorkerRabbitModel.State();
	}

	@Override
	public void extractRenderState(WorkerRabbit rabbit, WorkerRabbitModel.State s, float partialTick) {
		super.extractRenderState(rabbit, s, partialTick);
		s.job = rabbit.job();
		s.coat = rabbit.coat();
		s.resting = rabbit.resting();
	}
}
