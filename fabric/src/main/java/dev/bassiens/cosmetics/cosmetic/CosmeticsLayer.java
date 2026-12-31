package dev.bassiens.cosmetics.cosmetic;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.bassiens.cosmetics.CosmeticMod;
import dev.bassiens.cosmetics.config.Configs;
import dev.bassiens.cosmetics.physics.JiggleBone;
import dev.bassiens.cosmetics.physics.PlayerPhysics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

/** Draws the equipped cosmetics on the local player. */
public final class CosmeticsLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	private static final int FULL_BRIGHT = 0xF000F0;
	private static final int PINK = 0xFFF2A0B8;
	private static final int TIP = 0xFFF4F0EA;

	public CosmeticsLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
		super(parent);
	}

	@Override
	public void submit(PoseStack poses, SubmitNodeCollector collector, int light, AvatarRenderState state,
					   float yRot, float xRot) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.player == null || state.id != minecraft.player.getId() || state.isInvisible) {
			return;
		}
		Configs config = CosmeticMod.config();
		PlayerPhysics physics = CosmeticMod.physics();
		float t = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);

		LibraryRenderer.submit(getParentModel(), poses, collector, light, state, t);

		poses.pushPose();
		getParentModel().head.translateAndRotate(poses);
		if (config.isEquipped(Cosmetic.CAT_EARS)) {
			int color = config.color(Cosmetic.CAT_EARS);
			ear(poses, collector, light, color, -2.6f, physics.leftEar, t);
			ear(poses, collector, light, color, 2.6f, physics.rightEar, t);
		}
		if (config.isEquipped(Cosmetic.TOP_HAT)) {
			poses.pushPose();
			rotate(poses, 0, -8.5f, 0, physics.hat, t);
			int color = config.color(Cosmetic.TOP_HAT);
			Boxes.box(poses, collector, light, color, -5, -0.8f, -5, 10, 0.8f, 10);
			Boxes.box(poses, collector, light, color, -3, -6.8f, -3, 6, 6, 6);
			Boxes.box(poses, collector, light, 0xFFB03040, -3.1f, -2.2f, -3.1f, 6.2f, 1.2f, 6.2f);
			poses.popPose();
		}
		if (config.isEquipped(Cosmetic.HALO)) {
			poses.pushPose();
			float bob = (float) Math.sin(state.ageInTicks * 0.1f) * 0.4f;
			// Sits above the top hat when both are worn.
			float height = config.isEquipped(Cosmetic.TOP_HAT) ? -18f : -12.5f;
			rotate(poses, 0, height + bob, 0, physics.halo, t);
			int color = config.color(Cosmetic.HALO);
			Boxes.box(poses, collector, FULL_BRIGHT, color, -4, 0, -4, 8, 1, 1);
			Boxes.box(poses, collector, FULL_BRIGHT, color, -4, 0, 3, 8, 1, 1);
			Boxes.box(poses, collector, FULL_BRIGHT, color, -4, 0, -3, 1, 1, 6);
			Boxes.box(poses, collector, FULL_BRIGHT, color, 3, 0, -3, 1, 1, 6);
			poses.popPose();
		}
		poses.popPose();

		if (config.isEquipped(Cosmetic.FOX_TAIL)) {
			tail(poses, collector, light, config.color(Cosmetic.FOX_TAIL), physics, t);
		}
	}

	private static void ear(PoseStack poses, SubmitNodeCollector collector, int light, int color,
							float x, JiggleBone bone, float t) {
		poses.pushPose();
		rotate(poses, x, -8, -1, bone, t);
		Boxes.box(poses, collector, light, color, -1.5f, -2, -0.5f, 3, 2, 1);
		Boxes.box(poses, collector, light, color, -1f, -3, -0.5f, 2, 1, 1);
		Boxes.box(poses, collector, light, color, -0.5f, -4, -0.5f, 1, 1, 1);
		Boxes.box(poses, collector, light, PINK, -0.75f, -2.2f, -0.65f, 1.5f, 2.2f, 0.2f);
		poses.popPose();
	}

	private void tail(PoseStack poses, SubmitNodeCollector collector, int light, int color,
					  PlayerPhysics physics, float t) {
		poses.pushPose();
		getParentModel().body.translateAndRotate(poses);
		poses.translate(0, 10.5f / 16f, 2f / 16f);
		poses.mulPose(Axis.XP.rotationDegrees(-35)); // rest pose droops
		float[] widths = {2.2f, 3.2f, 3.6f, 2.6f};
		for (int i = 0; i < PlayerPhysics.TAIL_SEGMENTS; i++) {
			rotate(poses, 0, 0, 0, physics.tail[i], t);
			if (i > 0) {
				poses.mulPose(Axis.XP.rotationDegrees(8)); // gentle upward curl
			}
			float w = widths[i];
			int segmentColor = i == PlayerPhysics.TAIL_SEGMENTS - 1 ? TIP : color;
			Boxes.box(poses, collector, light, segmentColor, -w / 2, -w / 2, 0, w, w, 3.6f);
			poses.translate(0, 0, 3.2f / 16f);
		}
		poses.popPose();
	}

	/** Moves to a pivot (in model pixels) and applies the bone's simulated rotation. */
	private static void rotate(PoseStack poses, float x, float y, float z, JiggleBone bone, float t) {
		poses.translate(x / 16f, y / 16f, z / 16f);
		poses.mulPose(Axis.YP.rotation(bone.yaw(t)));
		poses.mulPose(Axis.XP.rotation(bone.pitch(t)));
		poses.mulPose(Axis.ZP.rotation(bone.roll(t)));
	}
}
