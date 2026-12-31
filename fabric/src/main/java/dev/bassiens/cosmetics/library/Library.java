package dev.bassiens.cosmetics.library;

import com.google.gson.Gson;
import com.google.gson.JsonParser;
import dev.bassiens.cosmetics.CosmeticMod;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The cosmetics bundled in assets/cosmetics/library, parsed on first use. Render thread only. */
public final class Library {
	private static final String ROOT = "/assets/cosmetics/library/";
	private static final Map<Integer, BedrockModel> MODELS = new HashMap<>();
	private static List<Entry> entries;

	private Library() {}

	public static List<Entry> entries() {
		if (entries == null) {
			try (Reader reader = open("index.json")) {
				entries = List.of(new Gson().fromJson(reader, Entry[].class));
			} catch (IOException | RuntimeException e) {
				CosmeticMod.LOGGER.error("Could not read the cosmetic index", e);
				entries = List.of();
			}
		}
		return entries;
	}

	/** Returns the model, or null if it is broken (logged once). */
	public static BedrockModel model(int id) {
		if (!MODELS.containsKey(id)) {
			BedrockModel model = null;
			try (Reader reader = open(id + "/model.json")) {
				model = BedrockModel.parse(JsonParser.parseReader(reader).getAsJsonObject(), texture(id));
			} catch (IOException | RuntimeException e) {
				CosmeticMod.LOGGER.error("Could not load cosmetic {}", id, e);
			}
			MODELS.put(id, model);
		}
		return MODELS.get(id);
	}

	public static Identifier preview(int id) {
		return Identifier.fromNamespaceAndPath(CosmeticMod.MOD_ID, "library/" + id + "/preview.png");
	}

	private static Identifier texture(int id) {
		return Identifier.fromNamespaceAndPath(CosmeticMod.MOD_ID, "library/" + id + "/texture.png");
	}

	private static Reader open(String path) throws IOException {
		InputStream stream = Library.class.getResourceAsStream(ROOT + path);
		if (stream == null) {
			throw new IOException("Missing " + path);
		}
		return new InputStreamReader(stream, StandardCharsets.UTF_8);
	}
}
