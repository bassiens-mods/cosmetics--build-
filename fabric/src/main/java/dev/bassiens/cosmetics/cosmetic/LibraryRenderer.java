package dev.bassiens.cosmetics.cosmetic;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.bassiens.cosmetics.CosmeticMod;
import dev.bassiens.cosmetics.config.Configs;
import dev.bassiens.cosmetics.library.BedrockModel;
import dev.bassiens.cosmetics.library.Library;
import dev.bassiens.cosmetics.physics.PlayerPhysics;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

import java.util.Locale;

/** Places the equipped bundled hat, wings and pet on or beside the player. */
final class LibraryRenderer {
	private LibraryRenderer() {}

	static void submit(PlayerModel player, PoseStack poses, SubmitNodeCollector collector, int light,
					   AvatarRenderState state, float t) {
		Configs config = CosmeticMod.config();
		PlayerPhysics physics = CosmeticMod.physics();
		float seconds = state.ageInTicks / 20f;

		BedrockModel hat = equipped(config.hat);
		if (hat != null) {
			poses.pushPose();
			player.head.translateAndRotate(poses);
			place(poses, hat);
			hat.submit(poses, collector, light, hat.pickAnimation(), seconds, wobble(physics, t, false));
			poses.popPose();
		}

		BedrockModel wings = equipped(config.wings);
		if (wings != null) {
			poses.pushPose();
			player.body.translateAndRotate(poses);
			place(poses, wings);
			wings.submit(poses, collector, light, wings.pickAnimation(), seconds, wobble(physics, t, true));
			poses.popPose();
		}

		BedrockModel pet = equipped(config.pet);
		if (pet != null) {
			String animation;
			if (state.isFallFlying) {
				animation = pet.pickAnimation("fly", "idle");
			} else if (physics.groundSpeed() > 4.8f) {
				animation = pet.pickAnimation("run", "run_skip", "boost", "walk", "idle");
			} else if (physics.groundSpeed() > 0.5f) {
				animation = pet.pickAnimation("walk", "walk_skip", "fly", "idle");
			} else {
				animation = pet.pickAnimation("idle");
			}
			poses.pushPose();
			// Stand on the ground (24 pixels below the neck), just to the side and a little behind.
			poses.translate(-(6f / 16f + pet.halfWidth()), 24f / 16f, 6f / 16f);
			place(poses, pet);
			pet.submit(poses, collector, light, animation, seconds, wobble(physics, t, false));
			poses.popPose();
		}
	}

	private static BedrockModel equipped(int id) {
		return id > 0 ? Library.model(id) : null;
	}

	private static void place(PoseStack poses, BedrockModel model) {
		poses.translate(model.offsetX, model.offsetY, model.offsetZ);
		poses.scale(model.scale, model.scale, model.scale);
	}

	/** Adds spring motion to parts whose names say they should swing. */
	private static BedrockModel.Wobble wobble(PlayerPhysics physics, float t, boolean wings) {
		return (name, root, rotation) -> {
			String bone = name.toLowerCase(Locale.ROOT);
			if (wings && root) {
				rotation[0] += physics.halo.pitch(t) * 0.6f;
				rotation[2] += physics.halo.roll(t) * 0.4f;
			} else if (bone.contains("tail")) {
				rotation[0] += physics.tail[1].pitch(t) * 0.5f;
				rotation[1] += physics.tail[1].yaw(t) * 0.5f;
			} else if (bone.contains("ear") && !bone.contains("gear") && !bone.contains("beard")
				|| bone.contains("gill") || bone.contains("scarf") || bone.contains("balloon")) {
				rotation[0] += physics.leftEar.pitch(t) * 0.6f;
				rotation[2] += physics.leftEar.roll(t) * 0.6f;
			}
		};
	}
}
