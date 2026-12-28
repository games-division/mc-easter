// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.client;

import dev.easter.Easter;
import dev.easter.factory.WorkerRabbit;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;

/** A rabbit on its hind legs, in an apron, holding what its job needs. y runs down, 24 is the ground. */
final class WorkerRabbitModel extends EntityModel<WorkerRabbitModel.State> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(Easter.id("worker_rabbit"), "main");

	static final class State extends LivingEntityRenderState {
		WorkerRabbit.Job job = WorkerRabbit.Job.CHECK;
		int coat;
		boolean resting;
	}

	private final ModelPart body, head, rightArm, leftArm, rightFoot, leftFoot, rightEar, leftEar, eyes, brush, basket, beans, board;

	WorkerRabbitModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		rightFoot = root.getChild("right_foot");
		leftFoot = root.getChild("left_foot");
		head = body.getChild("head");
		rightArm = body.getChild("right_arm");
		leftArm = body.getChild("left_arm");
		basket = body.getChild("basket");
		eyes = head.getChild("eyes");
		rightEar = head.getChild("right_ear");
		leftEar = head.getChild("left_ear");
		brush = rightArm.getChild("brush");
		beans = body.getChild("beans");
		board = leftArm.getChild("board");
	}

	/** The patches of the texture (tools/build_data.py): fur, light fur, apron, pink, black, wicker, white, paint, cocoa. */
	private static CubeListBuilder fur(CubeListBuilder c) {
		return c.texOffs(0, 0);
	}

	static LayerDefinition create() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", fur(CubeListBuilder.create())
				.addBox(-3, -8.5F, -2.5F, 6, 7.5F, 5).addBox(-3.5F, -5.5F, -3, 7, 4.5F, 6)
				.texOffs(32, 0).addBox(-1.5F, -4, 2.8F, 3, 3, 2) // the tail
				.texOffs(32, 16).addBox(-3.2F, -6, -3.4F, 6.4F, 5.5F, 0.5F).addBox(-2, -8.6F, -2.8F, 4, 3, 0.5F)
				.addBox(-3.7F, -4.6F, -3.1F, 7.4F, 0.8F, 6.3F)
				.texOffs(0, 40).addBox(-1.5F, -3.8F, -3.6F, 3, 2, 0.3F), PartPose.offset(0, 24, 0));
		PartDefinition head = body.addOrReplaceChild("head", fur(CubeListBuilder.create())
				.addBox(-2.7F, -5, -2.8F, 5.4F, 5, 5.2F)
				.texOffs(32, 0).addBox(-1.6F, -2.4F, -3.6F, 3.2F, 2, 1.2F)
				.texOffs(0, 32).addBox(-0.5F, -2.7F, -3.9F, 1, 0.8F, 0.6F)
				.texOffs(0, 40).addBox(-0.6F, -0.7F, -3.3F, 1.2F, 0.9F, 0.4F), PartPose.offset(0, -8.3F, -0.2F));
		head.addOrReplaceChild("eyes", CubeListBuilder.create().texOffs(16, 32).addBox(-2.1F, -3.8F, -3, 1, 1.4F, 0.4F).addBox(1.1F, -3.8F, -3, 1, 1.4F, 0.4F)
				.texOffs(0, 40).addBox(-1.6F, -3.8F, -3.1F, 0.5F, 0.5F, 0.3F).addBox(1.6F, -3.8F, -3.1F, 0.5F, 0.5F, 0.3F), PartPose.ZERO);
		for (int side = -1; side <= 1; side += 2) {
			head.addOrReplaceChild(side < 0 ? "right_ear" : "left_ear", fur(CubeListBuilder.create()).addBox(-0.9F, -6.5F, -0.4F, 1.8F, 6.7F, 0.9F)
					.texOffs(0, 32).addBox(-0.5F, -5.8F, -0.6F, 1, 5, 0.4F), PartPose.offset(side * 1.4F, -4.8F, 0.3F));
			PartDefinition arm = body.addOrReplaceChild(side < 0 ? "right_arm" : "left_arm", fur(CubeListBuilder.create()).addBox(-0.9F, -0.5F, -0.9F, 1.8F, 4.5F, 1.8F)
					.texOffs(32, 0).addBox(-0.95F, 3.6F, -0.95F, 1.9F, 1.4F, 1.9F), PartPose.offset(side * 3.7F, -7.4F, 0));
			if (side < 0) {
				arm.addOrReplaceChild("brush", CubeListBuilder.create().texOffs(32, 32).addBox(-0.3F, 4.2F, -4.5F, 0.6F, 0.6F, 5)
						.texOffs(16, 40).addBox(-0.6F, 3.9F, -6, 1.2F, 1.2F, 1.6F), PartPose.ZERO);
			} else {
				arm.addOrReplaceChild("board", CubeListBuilder.create().texOffs(32, 32).addBox(-4, 4, -3.8F, 4.5F, 0.4F, 5)
						.texOffs(0, 40).addBox(-3.6F, 3.8F, -3.3F, 3.7F, 0.3F, 4), PartPose.ZERO);
			}
			root.addOrReplaceChild(side < 0 ? "right_foot" : "left_foot", fur(CubeListBuilder.create()).addBox(-1.2F, -1.4F, -3.6F, 2.4F, 1.4F, 5.6F), PartPose.offset(side * 1.8F, 24, 0));
		}
		body.addOrReplaceChild("basket", CubeListBuilder.create().texOffs(32, 32).addBox(-3.5F, -6.5F, -8, 7, 3, 4.4F)
				.texOffs(16, 40).addBox(-2.8F, -7.8F, -7.2F, 2, 2, 2).texOffs(32, 16).addBox(-0.5F, -8, -6.6F, 2, 2, 2).texOffs(0, 40).addBox(1.4F, -7.6F, -7.4F, 1.7F, 2, 2), PartPose.ZERO);
		body.addOrReplaceChild("beans", CubeListBuilder.create().texOffs(32, 32).addBox(-2.2F, -7.4F, -7.2F, 4.4F, 4, 3.4F)
				.texOffs(0, 48).addBox(-1.8F, -7.8F, -6.8F, 3.6F, 1, 2.6F), PartPose.ZERO);
		return LayerDefinition.create(mesh, 64, 64);
	}

	@Override
	public void setupAnim(State s) {
		super.setupAnim(s);
		WorkerRabbit.Job job = s.job;
		brush.visible = job == WorkerRabbit.Job.PAINT && !s.resting;
		basket.visible = job == WorkerRabbit.Job.CARRY && !s.resting;
		beans.visible = job == WorkerRabbit.Job.TIP && !s.resting;
		board.visible = job == WorkerRabbit.Job.CHECK && !s.resting;
		eyes.visible = !s.resting;
		float t = s.ageInTicks, step = Math.min(1, s.walkAnimationSpeed * 1.5F), pace = s.walkAnimationPos * 1.1F;
		head.yRot = s.yRot * Mth.DEG_TO_RAD;
		head.xRot = s.xRot * Mth.DEG_TO_RAD;
		rightEar.zRot = -0.12F;
		leftEar.zRot = 0.12F + Math.max(0, Mth.sin(t * 0.05F) - 0.9F) * 4;
		rightEar.xRot = leftEar.xRot = -0.1F + Mth.sin(t * 0.09F) * 0.04F;
		if (s.resting) {
			// Dozing where it sits.
			body.y = 25;
			body.xRot = 0.12F;
			head.yRot = 0;
			head.xRot = 0.55F + Mth.sin(t * 0.06F) * 0.06F;
			rightEar.zRot = -1.1F;
			leftEar.zRot = 1.1F;
			rightArm.xRot = leftArm.xRot = -0.5F;
			return;
		}
		// A hop as it goes.
		float hop = Math.abs(Mth.sin(pace)) * step;
		body.y = 24 - hop * 2;
		rightFoot.y = leftFoot.y = 24 - hop * 1.5F;
		rightFoot.xRot = leftFoot.xRot = hop * 0.5F;
		switch (job) {
			case PICK -> {
				rightArm.xRot = -2.5F + Mth.sin(t * 0.16F) * 0.45F;
				leftArm.xRot = -2.5F - Mth.sin(t * 0.16F) * 0.45F;
				head.xRot -= 0.35F;
			}
			case TIP -> {
				float tip = Math.max(0, Mth.sin(t * 0.06F));
				rightArm.xRot = leftArm.xRot = -1.15F;
				beans.xRot = tip * 0.35F;
				body.xRot = tip * 0.22F;
			}
			case PAINT -> {
				rightArm.xRot = -0.9F + Mth.sin(t * 0.3F) * 0.12F;
				rightArm.yRot = -0.25F + Mth.sin(t * 0.22F) * 0.35F;
				leftArm.xRot = -0.8F;
				head.xRot += 0.25F;
			}
			case PACK -> {
				rightArm.xRot = -1 + Mth.sin(t * 0.2F) * 0.35F;
				leftArm.xRot = -1 + Mth.sin(t * 0.2F + 0.6F) * 0.35F;
				rightArm.yRot = -0.2F;
				leftArm.yRot = 0.2F;
				head.xRot += 0.25F;
			}
			case CARRY -> rightArm.xRot = leftArm.xRot = -1.1F;
			case CHECK -> {
				leftArm.xRot = -0.95F;
				rightArm.xRot = -1 + Mth.sin(t * 0.45F) * 0.06F;
				rightArm.yRot = -0.5F;
				head.xRot += Mth.sin(t * 0.07F) > 0 ? 0.25F : 0;
			}
		}
	}
}
