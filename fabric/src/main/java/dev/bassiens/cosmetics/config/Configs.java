package dev.bassiens.cosmetics.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import dev.bassiens.cosmetics.CosmeticMod;
import dev.bassiens.cosmetics.cosmetic.Cosmetic;
import dev.bassiens.cosmetics.cosmetic.Palette;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Client settings stored in config/cosmetics.json. Grows with later phases. */
public final class Configs {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	public String selectedAvatar = "";
	public boolean panic = false;
	public boolean jigglePhysics = true;
	public float jiggleStrength = 1.0f;
	public boolean jiggleDebug = false;

	/** Ids of the equipped bundled cosmetics; 0 means none. */
	/** Armor kept visible over a skin: helmet, chest, legs, boots. */
	public boolean[] showArmor = new boolean[4];
	public int hat;
	public int wings;
	public int pet;
	/** Chosen outfit per avatar. */
	public Map<String, String> outfits = new HashMap<>();
	public Set<String> equipped = new HashSet<>();
	public Map<String, Integer> colors = new HashMap<>();

	public boolean isEquipped(Cosmetic cosmetic) {
		return equipped.contains(cosmetic.name());
	}

	public void toggle(Cosmetic cosmetic) {
		if (!equipped.remove(cosmetic.name())) {
			equipped.add(cosmetic.name());
		}
	}

	public int colorIndex(Cosmetic cosmetic) {
		Integer index = colors.get(cosmetic.name());
		return Math.floorMod(index == null ? Palette.defaultIndex(cosmetic) : index, Palette.NAMES.length);
	}

	public int color(Cosmetic cosmetic) {
		return Palette.color(colorIndex(cosmetic));
	}

	public String outfit(String avatar) {
		return outfits.getOrDefault(avatar, "");
	}

	public int selected(String kind) {
		return switch (kind) {
			case "hat" -> hat;
			case "wings" -> wings;
			case "pet" -> pet;
			default -> 0;
		};
	}

	/** Equips the cosmetic, or takes it off if it is already worn. */
	public void toggle(String kind, int id) {
		int next = selected(kind) == id ? 0 : id;
		switch (kind) {
			case "hat" -> hat = next;
			case "wings" -> wings = next;
			case "pet" -> pet = next;
			default -> { }
		}
	}

	public void nextColor(Cosmetic cosmetic) {
		colors.put(cosmetic.name(), (colorIndex(cosmetic) + 1) % Palette.NAMES.length);
	}

	public static Configs load(Path file) {
		Configs result = null;
		if (Files.exists(file)) {
			try (Reader reader = Files.newBufferedReader(file)) {
				result = GSON.fromJson(reader, Configs.class);
			} catch (IOException | JsonParseException e) {
				// Keep the broken file so the user can fix it by hand.
				CosmeticMod.LOGGER.warn("Could not read {}, using defaults", file, e);
				return new Configs();
			}
		}
		if (result == null) {
			result = new Configs();
		}
		// A hand-edited file can set these to null.
		if (result.equipped == null) {
			result.equipped = new HashSet<>();
		}
		if (result.outfits == null) {
			result.outfits = new HashMap<>();
		}
		if (result.colors == null) {
			result.colors = new HashMap<>();
		}
		result.save(file);
		return result;
	}

	public void save(Path file) {
		try {
			Files.createDirectories(file.getParent());
			Files.writeString(file, GSON.toJson(this));
		} catch (IOException e) {
			CosmeticMod.LOGGER.warn("Could not save {}", file, e);
		}
	}
}
