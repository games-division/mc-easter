// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.client;

import dev.easter.Easter;
import dev.easter.bunny.EasterBunny;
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

/** Tall and round, in a lilac waistcoat and a bow tie, one ear flopped over, with a basket of eggs on his back. y runs down, 24 is the ground. */
final class EasterBunnyModel extends EntityModel<EasterBunnyModel.State> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(Easter.id("easter_bunny"), "main");

	static final class State extends LivingEntityRenderState {
		float wave;
	}

	private final ModelPart body, head, rightArm, leftArm, rightFoot, leftFoot, rightEar, leftEar;

	EasterBunnyModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		rightFoot = root.getChild("right_foot");
		leftFoot = root.getChild("left_foot");
		head = body.getChild("head");
		rightArm = body.getChild("right_arm");
		leftArm = body.getChild("left_arm");
		rightEar = head.getChild("right_ear");
		leftEar = head.getChild("left_ear");
	}

	/** Patches of the texture (tools/build_data.py): fur 0,0; white 64,0; lilac 64,32; pink 0,64; dark 32,64; wicker 64,64; gold 0,80; rose 32,80; blue 0,96; green 32,96; violet 64,96. */
	static LayerDefinition create() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-4.8F, -12.5F, -4, 9.6F, 11.5F, 8).addBox(-5.4F, -9.5F, -4.6F, 10.8F, 7, 9.2F).addBox(-3.9F, -16, -3.3F, 7.8F, 4, 6.6F)
				.texOffs(64, 0).addBox(-2, -12, -4.9F, 4, 9.5F, 1).addBox(-2, -5.5F, 4, 4, 4, 3) // belly and tail
				.texOffs(64, 32).addBox(-5.7F, -12.8F, -5, 3.9F, 7.2F, 9.9F).addBox(1.8F, -12.8F, -5, 3.9F, 7.2F, 9.9F)
				.addBox(-4.3F, -16.2F, -3.8F, 8.6F, 3.8F, 7.5F).addBox(-2, -12.8F, 3.9F, 4, 7.2F, 1)
				.texOffs(0, 80).addBox(1.9F, -11.5F, -5.3F, 0.9F, 0.9F, 0.5F).addBox(1.9F, -9.4F, -5.3F, 0.9F, 0.9F, 0.5F).addBox(1.9F, -7.3F, -5.3F, 0.9F, 0.9F, 0.5F)
				.texOffs(32, 80).addBox(-2.9F, -16.8F, -4.6F, 2.3F, 2.6F, 1).addBox(0.6F, -16.8F, -4.6F, 2.3F, 2.6F, 1).addBox(-0.7F, -16.2F, -4.9F, 1.4F, 1.4F, 1.4F)
				// The basket on his back, with its straps.
				.texOffs(64, 64).addBox(-4, -14.5F, 5, 8, 7.5F, 4.5F).addBox(-4.4F, -15.2F, 4.7F, 8.8F, 1.2F, 5.2F)
				.addBox(-3.7F, -15.9F, -4.1F, 1.1F, 3.6F, 8.6F).addBox(2.6F, -15.9F, -4.1F, 1.1F, 3.6F, 8.6F)
				.texOffs(0, 80).addBox(-3.3F, -17.5F, 5.8F, 2.6F, 3.4F, 2.6F).texOffs(0, 96).addBox(-0.6F, -18, 6.2F, 2.5F, 3.6F, 2.5F)
				.texOffs(32, 80).addBox(1.3F, -17.2F, 5.5F, 2.3F, 3, 2.3F).texOffs(32, 96).addBox(-1.6F, -16.8F, 7.3F, 2.2F, 2.8F, 2.2F), PartPose.offset(0, 24, 0));
		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-4, -7.2F, -4, 8, 7.2F, 7.4F)
				.texOffs(64, 0).addBox(-2.6F, -3.4F, -5.2F, 5.2F, 2.9F, 1.6F).addBox(-0.9F, -1, -4.8F, 1.8F, 1.5F, 0.6F)
				.addBox(-2.9F, -5.6F, -4.35F, 0.7F, 0.7F, 0.3F).addBox(2.2F, -5.6F, -4.35F, 0.7F, 0.7F, 0.3F)
				.texOffs(0, 64).addBox(-0.8F, -3.9F, -5.6F, 1.6F, 1.2F, 0.8F).addBox(-3.9F, -3, -4.2F, 1.3F, 0.9F, 0.4F).addBox(2.6F, -3, -4.2F, 1.3F, 0.9F, 0.4F)
				.texOffs(32, 64).addBox(-2.9F, -5.6F, -4.25F, 1.5F, 2.1F, 0.4F).addBox(1.4F, -5.6F, -4.25F, 1.5F, 2.1F, 0.4F), PartPose.offset(0, -16.2F, 0));
		for (int side = -1; side <= 1; side += 2) {
			PartDefinition ear = head.addOrReplaceChild(side < 0 ? "right_ear" : "left_ear", CubeListBuilder.create()
					.texOffs(0, 0).addBox(-1.3F, -6, -0.6F, 2.6F, 6.4F, 1.3F).texOffs(0, 64).addBox(-0.8F, -5.8F, -0.8F, 1.6F, 5.4F, 0.4F), PartPose.offset(side * 2, -7, 0.4F));
			ear.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(0, 0).addBox(-1.15F, -4.6F, -0.5F, 2.3F, 5, 1.1F)
					.texOffs(0, 64).addBox(-0.7F, -4, -0.7F, 1.4F, 4.2F, 0.4F), PartPose.offsetAndRotation(0, -5.8F, 0, side < 0 ? 2.1F : 0, 0, side < 0 ? -0.25F : 0.06F));
			body.addOrReplaceChild(side < 0 ? "right_arm" : "left_arm", CubeListBuilder.create().texOffs(0, 0).addBox(-1.3F, -0.8F, -1.3F, 2.6F, 7.4F, 2.6F)
					.texOffs(64, 0).addBox(-1.45F, 6, -1.45F, 2.9F, 2, 2.9F).texOffs(64, 32).addBox(-1.5F, -1, -1.5F, 3, 2, 3), PartPose.offset(side * 5.3F, -14.6F, 0));
			root.addOrReplaceChild(side < 0 ? "right_foot" : "left_foot", CubeListBuilder.create().texOffs(0, 0).addBox(-1.7F, -2.2F, -6, 3.4F, 2.2F, 9)
					.texOffs(64, 0).addBox(-1.2F, -2.1F, -6.2F, 2.4F, 1.6F, 0.6F), PartPose.offset(side * 2.8F, 24, 0));
		}
		return LayerDefinition.create(mesh, 128, 128);
	}

	@Override
	public void setupAnim(State s) {
		super.setupAnim(s);
		float t = s.ageInTicks, step = Math.min(1, s.walkAnimationSpeed * 1.5F), hop = Math.abs(Mth.sin(s.walkAnimationPos * 0.7F)) * step;
		head.yRot = s.yRot * Mth.DEG_TO_RAD;
		head.xRot = s.xRot * Mth.DEG_TO_RAD;
		body.y = 24 - hop * 4;
		body.xRot = hop * 0.12F;
		rightFoot.y = leftFoot.y = 24 - hop * 3;
		rightFoot.xRot = leftFoot.xRot = hop * 0.6F;
		rightEar.zRot = -0.2F;
		leftEar.zRot = 0.14F + Math.max(0, Mth.sin(t * 0.05F) - 0.9F) * 3;
		rightEar.xRot = leftEar.xRot = -0.08F + Mth.sin(t * 0.08F) * 0.04F - hop * 0.3F;
		rightArm.zRot = 0.14F;
		leftArm.zRot = -0.14F;
		rightArm.xRot = leftArm.xRot = -0.25F + Mth.sin(t * 0.07F) * 0.05F - hop * 0.6F;
		if (s.wave > 0) {
			float in = Math.min(1, Math.min(s.wave, EasterBunny.WAVE_TICKS - s.wave) / 6);
			leftArm.xRot = Mth.lerp(in, leftArm.xRot, 0);
			leftArm.zRot = Mth.lerp(in, leftArm.zRot, -2.5F + 0.35F * Mth.sin(s.wave * 0.6F));
		}
	}
}
