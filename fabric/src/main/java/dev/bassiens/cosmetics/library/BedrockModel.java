package dev.bassiens.cosmetics.library;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A Bedrock-format geometry (1.12.0) with its animations.
 *
 * <p>Internally everything is in blocks with Y pointing down, like Minecraft's entity models:
 * a Bedrock point (x, y, z) in pixels becomes (x, -y, z) / 16.
 */
public final class BedrockModel {
	/** Extra rotation (radians, XYZ) for a bone, used for jiggle physics. */
	public interface Wobble {
		void apply(String bone, boolean root, float[] rotation);
	}

	private record Quad(float[][] corners, float[][] uvs, float nx, float ny, float nz) {}

	private static final class Bone {
		String name;
		float[] pivot;
		float[] rotation;
		final List<Quad> quads = new ArrayList<>();
		final List<Bone> children = new ArrayList<>();
	}

	private record BoneAnimation(Channel rotation, Channel position, Channel scale) {}

	private record Animation(boolean loop, float length, Map<String, BoneAnimation> bones) {}

	private final List<Bone> roots = new ArrayList<>();
	private final Map<String, Animation> animations = new HashMap<>();
	private final RenderType renderType;
	/** Placement authored in the file, in blocks, already converted to Y-down. */
	public final float offsetX, offsetY, offsetZ, scale;
	/** Half the width of the model in blocks, used to stand pets beside the player. */
	private float halfWidth;

	private BedrockModel(JsonObject json, Identifier texture) {
		renderType = RenderTypes.entityCutoutNoCull(texture);
		offsetX = number(json, "x", 0);
		offsetY = -number(json, "y", 0);
		offsetZ = number(json, "z", 0);
		scale = number(json, "scale", 1);
	}

	public float halfWidth() {
		return halfWidth * scale;
	}

	static BedrockModel parse(JsonObject json, Identifier texture) {
		BedrockModel model = new BedrockModel(json, texture);
		JsonObject geometry = json.getAsJsonObject("model").getAsJsonArray("minecraft:geometry")
			.get(0).getAsJsonObject();
		JsonObject description = geometry.getAsJsonObject("description");
		float textureWidth = number(description, "texture_width", 64);
		float textureHeight = number(description, "texture_height", 64);

		Map<String, Bone> byName = new HashMap<>();
		List<String[]> links = new ArrayList<>();
		for (JsonElement element : geometry.getAsJsonArray("bones")) {
			JsonObject source = element.getAsJsonObject();
			Bone bone = new Bone();
			bone.name = source.get("name").getAsString();
			bone.pivot = point(source, "pivot");
			bone.rotation = triple(source, "rotation");
			boolean mirror = source.has("mirror") && source.get("mirror").getAsBoolean();
			if (source.has("cubes")) {
				for (JsonElement cube : source.getAsJsonArray("cubes")) {
					model.addCube(bone, cube.getAsJsonObject(), mirror, textureWidth, textureHeight);
				}
			}
			byName.put(bone.name, bone);
			links.add(new String[] {bone.name, source.has("parent") ? source.get("parent").getAsString() : null});
		}
		for (String[] link : links) {
			Bone parent = link[1] == null ? null : byName.get(link[1]);
			(parent == null ? model.roots : parent.children).add(byName.get(link[0]));
		}

		if (json.has("animation") && json.get("animation").isJsonObject()) {
			JsonObject all = json.getAsJsonObject("animation").getAsJsonObject("animations");
			for (Map.Entry<String, JsonElement> entry : all.entrySet()) {
				model.animations.put(entry.getKey(), animation(entry.getValue().getAsJsonObject()));
			}
		}
		return model;
	}

	private static Animation animation(JsonObject json) {
		Map<String, BoneAnimation> bones = new HashMap<>();
		float longest = 0;
		if (json.has("bones")) {
			for (Map.Entry<String, JsonElement> entry : json.getAsJsonObject("bones").entrySet()) {
				JsonObject bone = entry.getValue().getAsJsonObject();
				Channel rotation = bone.has("rotation") ? Channel.parse(bone.get("rotation")) : null;
				Channel position = bone.has("position") ? Channel.parse(bone.get("position")) : null;
				Channel scale = bone.has("scale") ? Channel.parse(bone.get("scale")) : null;
				for (Channel channel : new Channel[] {rotation, position, scale}) {
					if (channel != null) {
						longest = Math.max(longest, channel.length());
					}
				}
				bones.put(entry.getKey(), new BoneAnimation(rotation, position, scale));
			}
		}
		boolean loop = json.has("loop") && "true".equals(json.get("loop").getAsString());
		return new Animation(loop, number(json, "animation_length", longest), bones);
	}

	/**
	 * Picks the first animation whose name ends with one of {@code wanted} (in order), falling back
	 * to the only animation a simple model has.
	 */
	public String pickAnimation(String... wanted) {
		for (String suffix : wanted) {
			for (String name : animations.keySet()) {
				if (name.endsWith("." + suffix)) {
					return name;
				}
			}
		}
		return animations.size() == 1 ? animations.keySet().iterator().next() : null;
	}

	public void submit(PoseStack poses, SubmitNodeCollector collector, int light, String animationName,
					   float seconds, Wobble wobble) {
		Animation animation = animationName == null ? null : animations.get(animationName);
		float time = 0;
		if (animation != null && animation.length > 0) {
			time = animation.loop ? seconds % animation.length : Math.min(seconds, animation.length);
		}
		for (Bone root : roots) {
			submit(root, true, poses, collector, light, animation, time, wobble);
		}
	}

	private void submit(Bone bone, boolean root, PoseStack poses, SubmitNodeCollector collector, int light,
						Animation animation, float time, Wobble wobble) {
		float[] rotation = {0, 0, 0};
		float[] position = {0, 0, 0};
		float[] size = {1, 1, 1};
		BoneAnimation animated = animation == null ? null : animation.bones.get(bone.name);
		if (animated != null) {
			if (animated.rotation != null) {
				animated.rotation.sample(time, rotation);
			}
			if (animated.position != null) {
				animated.position.sample(time, position);
			}
			if (animated.scale != null) {
				size = new float[] {0, 0, 0};
				animated.scale.sample(time, size);
			}
		}
		// Animations use a zero scale to hide parts.
		if (Math.abs(size[0]) < 0.001f || Math.abs(size[1]) < 0.001f || Math.abs(size[2]) < 0.001f) {
			return;
		}
		float[] extra = {0, 0, 0};
		wobble.apply(bone.name, root, extra);

		poses.pushPose();
		poses.translate((bone.pivot[0] + position[0] / 16f), (bone.pivot[1] - position[1] / 16f),
			(bone.pivot[2] + position[2] / 16f));
		poses.mulPose(Axis.ZP.rotation((float) Math.toRadians(bone.rotation[2] + rotation[2]) + extra[2]));
		poses.mulPose(Axis.YP.rotation((float) Math.toRadians(bone.rotation[1] + rotation[1]) + extra[1]));
		poses.mulPose(Axis.XP.rotation((float) Math.toRadians(bone.rotation[0] + rotation[0]) + extra[0]));
		poses.scale(size[0], size[1], size[2]);
		poses.translate(-bone.pivot[0], -bone.pivot[1], -bone.pivot[2]);

		if (!bone.quads.isEmpty()) {
			List<Quad> quads = bone.quads;
			collector.submitCustomGeometry(poses, renderType, (pose, out) -> {
				for (Quad quad : quads) {
					for (int i = 0; i < 4; i++) {
						out.addVertex(pose, quad.corners[i][0], quad.corners[i][1], quad.corners[i][2])
							.setColor(0xFFFFFFFF)
							.setUv(quad.uvs[i][0], quad.uvs[i][1])
							.setOverlay(OverlayTexture.NO_OVERLAY)
							.setLight(light)
							.setNormal(pose, quad.nx, quad.ny, quad.nz);
					}
				}
			});
		}
		for (Bone child : bone.children) {
			submit(child, false, poses, collector, light, animation, time, wobble);
		}
		poses.popPose();
	}

	private void addCube(Bone bone, JsonObject cube, boolean boneMirror, float textureWidth, float textureHeight) {
		float[] origin = triple(cube, "origin");
		float[] size = triple(cube, "size");
		float inflate = number(cube, "inflate", 0);
		float x0 = (origin[0] - inflate) / 16f;
		float x1 = (origin[0] + size[0] + inflate) / 16f;
		float y0 = -(origin[1] + size[1] + inflate) / 16f; // top
		float y1 = -(origin[1] - inflate) / 16f;
		float z0 = (origin[2] - inflate) / 16f; // front
		float z1 = (origin[2] + size[2] + inflate) / 16f;
		halfWidth = Math.max(halfWidth, Math.max(Math.abs(x0), Math.abs(x1)));

		Matrix4f transform = new Matrix4f();
		if (cube.has("rotation")) {
			float[] pivot = cube.has("pivot") ? point(cube, "pivot") : new float[] {0, 0, 0};
			float[] r = triple(cube, "rotation");
			transform.translate(pivot[0], pivot[1], pivot[2])
				.rotateZ((float) Math.toRadians(r[2]))
				.rotateY((float) Math.toRadians(r[1]))
				.rotateX((float) Math.toRadians(r[0]))
				.translate(-pivot[0], -pivot[1], -pivot[2]);
		}

		boolean mirror = cube.has("mirror") ? cube.get("mirror").getAsBoolean() : boneMirror;
		// Corners of each face as seen from outside: top-left, top-right, bottom-right, bottom-left.
		float[][][] faces = {
			{{x0, y0, z0}, {x1, y0, z0}, {x1, y1, z0}, {x0, y1, z0}}, // north (front)
			{{x1, y0, z1}, {x0, y0, z1}, {x0, y1, z1}, {x1, y1, z1}}, // south (back)
			{{x0, y0, z1}, {x0, y0, z0}, {x0, y1, z0}, {x0, y1, z1}}, // east (-x here)
			{{x1, y0, z0}, {x1, y0, z1}, {x1, y1, z1}, {x1, y1, z0}}, // west (+x here)
			{{x0, y0, z1}, {x1, y0, z1}, {x1, y0, z0}, {x0, y0, z0}}, // up
			{{x0, y1, z1}, {x1, y1, z1}, {x1, y1, z0}, {x0, y1, z0}}  // down
		};
		float[][] normals = {{0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}, {0, -1, 0}, {0, 1, 0}};
		String[] names = {"north", "south", "east", "west", "up", "down"};
		// Area of each face; flat cubes only draw one side of the plane to avoid flickering.
		float[] area = {size[0] * size[1], 0, size[2] * size[1], 0, size[0] * size[2], 0};
		area[1] = size[2] == 0 ? 0 : area[0];
		area[3] = size[0] == 0 ? 0 : area[2];
		area[5] = size[1] == 0 ? 0 : area[4];

		JsonElement uv = cube.get("uv");
		float u = 0, v = 0;
		float w = (float) Math.floor(size[0]), h = (float) Math.floor(size[1]), d = (float) Math.floor(size[2]);
		float[][] boxUv = null;
		if (uv.isJsonArray()) {
			u = uv.getAsJsonArray().get(0).getAsFloat();
			v = uv.getAsJsonArray().get(1).getAsFloat();
			boxUv = new float[][] {
				{u + d, v + d, w, h},
				{u + d + w + d, v + d, w, h},
				{u, v + d, d, h},
				{u + d + w, v + d, d, h},
				{u + d, v, w, d},
				{u + d + w, v, w, d}
			};
		}

		for (int face = 0; face < 6; face++) {
			if (area[face] == 0) {
				continue;
			}
			float[] rect;
			if (boxUv != null) {
				// Mirrored boxes swap the two sides and flip every face horizontally.
				int from = mirror && (face == 2 || face == 3) ? 5 - face : face;
				rect = boxUv[from].clone();
				if (mirror) {
					rect[0] += rect[2];
					rect[2] = -rect[2];
				}
			} else {
				JsonObject perFace = uv.getAsJsonObject().getAsJsonObject(names[face]);
				if (perFace == null) {
					continue;
				}
				JsonArray start = perFace.getAsJsonArray("uv");
				JsonArray span = perFace.getAsJsonArray("uv_size");
				rect = new float[] {start.get(0).getAsFloat(), start.get(1).getAsFloat(),
					span.get(0).getAsFloat(), span.get(1).getAsFloat()};
			}
			float left = rect[0] / textureWidth, right = (rect[0] + rect[2]) / textureWidth;
			float top = rect[1] / textureHeight, bottom = (rect[1] + rect[3]) / textureHeight;
			float[][] corners = new float[4][];
			for (int i = 0; i < 4; i++) {
				Vector3f p = transform.transformPosition(new Vector3f(faces[face][i][0], faces[face][i][1], faces[face][i][2]));
				corners[i] = new float[] {p.x, p.y, p.z};
			}
			Vector3f n = transform.transformDirection(new Vector3f(normals[face][0], normals[face][1], normals[face][2]));
			bone.quads.add(new Quad(corners,
				new float[][] {{left, top}, {right, top}, {right, bottom}, {left, bottom}}, n.x, n.y, n.z));
		}
	}

	/** A Bedrock position converted to blocks, Y down. */
	private static float[] point(JsonObject json, String key) {
		float[] value = triple(json, key);
		return new float[] {value[0] / 16f, -value[1] / 16f, value[2] / 16f};
	}

	private static float[] triple(JsonObject json, String key) {
		if (!json.has(key)) {
			return new float[] {0, 0, 0};
		}
		JsonArray array = json.getAsJsonArray(key);
		return new float[] {array.get(0).getAsFloat(), array.get(1).getAsFloat(), array.get(2).getAsFloat()};
	}

	private static float number(JsonObject json, String key, float fallback) {
		return json.has(key) ? json.get(key).getAsFloat() : fallback;
	}
}
