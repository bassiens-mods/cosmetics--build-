package dev.bassiens.cosmetics.library;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.Map;
import java.util.TreeMap;

/** One animated property (rotation, position or scale) of one bone. */
final class Channel {
	private record Key(float[] pre, float[] post, boolean smooth) {}

	private final TreeMap<Float, Key> keys = new TreeMap<>();

	static Channel parse(JsonElement json) {
		Channel channel = new Channel();
		if (json.isJsonObject() && !json.getAsJsonObject().has("vector") && !json.getAsJsonObject().has("post")) {
			for (Map.Entry<String, JsonElement> frame : json.getAsJsonObject().entrySet()) {
				channel.keys.put(Float.parseFloat(frame.getKey()), key(frame.getValue()));
			}
		} else {
			channel.keys.put(0f, key(json)); // constant value
		}
		return channel;
	}

	private static Key key(JsonElement json) {
		if (json.isJsonObject()) {
			JsonObject object = json.getAsJsonObject();
			if (object.has("vector")) {
				float[] value = vector(object.get("vector"));
				return new Key(value, value, false);
			}
			float[] post = vector(object.has("post") ? object.get("post") : object.get("pre"));
			float[] pre = object.has("pre") ? vector(object.get("pre")) : post;
			boolean smooth = object.has("lerp_mode") && "catmullrom".equals(object.get("lerp_mode").getAsString());
			return new Key(pre, post, smooth);
		}
		float[] value = vector(json);
		return new Key(value, value, false);
	}

	private static float[] vector(JsonElement json) {
		if (json.isJsonObject()) {
			return vector(json.getAsJsonObject().get("vector"));
		}
		if (json.isJsonArray()) {
			JsonArray array = json.getAsJsonArray();
			return new float[] {array.get(0).getAsFloat(), array.get(1).getAsFloat(), array.get(2).getAsFloat()};
		}
		float value = json.getAsFloat();
		return new float[] {value, value, value};
	}

	float length() {
		return keys.isEmpty() ? 0 : keys.lastKey();
	}

	/** Adds the value at {@code time} seconds into {@code out}. */
	void sample(float time, float[] out) {
		Map.Entry<Float, Key> from = keys.floorEntry(time);
		Map.Entry<Float, Key> to = keys.higherEntry(time);
		if (from == null || to == null) {
			float[] value = from == null ? to.getValue().pre : from.getValue().post;
			for (int i = 0; i < 3; i++) {
				out[i] += value[i];
			}
			return;
		}
		float t = (time - from.getKey()) / (to.getKey() - from.getKey());
		float[] p1 = from.getValue().post;
		float[] p2 = to.getValue().pre;
		boolean smooth = from.getValue().smooth || to.getValue().smooth;
		Map.Entry<Float, Key> before = keys.lowerEntry(from.getKey());
		Map.Entry<Float, Key> after = keys.higherEntry(to.getKey());
		float[] p0 = before == null ? p1 : before.getValue().post;
		float[] p3 = after == null ? p2 : after.getValue().pre;
		for (int i = 0; i < 3; i++) {
			out[i] += smooth ? catmullRom(p0[i], p1[i], p2[i], p3[i], t) : p1[i] + (p2[i] - p1[i]) * t;
		}
	}

	private static float catmullRom(float p0, float p1, float p2, float p3, float t) {
		return 0.5f * (2 * p1 + (p2 - p0) * t + (2 * p0 - 5 * p1 + 4 * p2 - p3) * t * t
			+ (3 * p1 - p0 - 3 * p2 + p3) * t * t * t);
	}
}
