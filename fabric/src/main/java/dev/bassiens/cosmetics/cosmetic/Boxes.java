package dev.bassiens.cosmetics.cosmetic;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.bassiens.cosmetics.CosmeticMod;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/** Submits flat-colored boxes. Coordinates are in model pixels (16 per block), Y pointing down. */
final class Boxes {
	private static final Identifier WHITE =
		Identifier.fromNamespaceAndPath(CosmeticMod.MOD_ID, "textures/white.png");
	private static final RenderType TYPE = RenderTypes.entityCutoutNoCull(WHITE);

	private Boxes() {}

	static void box(PoseStack poses, SubmitNodeCollector collector, int light, int color,
					float x, float y, float z, float width, float height, float depth) {
		float x0 = x / 16f, x1 = (x + width) / 16f;
		float y0 = y / 16f, y1 = (y + height) / 16f;
		float z0 = z / 16f, z1 = (z + depth) / 16f;
		collector.submitCustomGeometry(poses, TYPE, (pose, out) -> {
			float[][][] faces = {
				{{x0, y0, z0}, {x1, y0, z0}, {x1, y1, z0}, {x0, y1, z0}},
				{{x1, y0, z1}, {x0, y0, z1}, {x0, y1, z1}, {x1, y1, z1}},
				{{x0, y0, z1}, {x0, y0, z0}, {x0, y1, z0}, {x0, y1, z1}},
				{{x1, y0, z0}, {x1, y0, z1}, {x1, y1, z1}, {x1, y1, z0}},
				{{x0, y0, z1}, {x1, y0, z1}, {x1, y0, z0}, {x0, y0, z0}},
				{{x0, y1, z0}, {x1, y1, z0}, {x1, y1, z1}, {x0, y1, z1}}
			};
			float[][] normals = {{0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}, {0, -1, 0}, {0, 1, 0}};
			for (int face = 0; face < 6; face++) {
				for (float[] v : faces[face]) {
					out.addVertex(pose, v[0], v[1], v[2])
						.setColor(color)
						.setUv(0.5f, 0.5f)
						.setOverlay(OverlayTexture.NO_OVERLAY)
						.setLight(light)
						.setNormal(pose, normals[face][0], normals[face][1], normals[face][2]);
				}
			}
		});
	}
}
