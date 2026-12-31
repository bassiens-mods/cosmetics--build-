package dev.bassiens.cosmetics.avatar;

import dev.bassiens.cosmetics.CosmeticMod;
import net.minecraft.client.Minecraft;
import org.figuramc.figura.FiguraMod;
import org.figuramc.figura.avatar.Avatar;
import org.figuramc.figura.avatar.AvatarManager;
import org.figuramc.figura.avatar.local.LocalAvatarFetcher;
import org.figuramc.figura.lua.api.action_wheel.Action;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/** Which avatar is worn. Loading and running it is the engine's job. */
public final class Wardrobe {
	private Wardrobe() {}

	private static String applied = "";
	private static int retry;

	public static Path folder() {
		return LocalAvatarFetcher.getLocalAvatarDirectory();
	}

	/** Every folder holding an avatar, as a path relative to the avatar folder. */
	public static List<String> list() {
		List<String> found = new ArrayList<>();
		scan(folder(), 0, found);
		Collections.sort(found, String.CASE_INSENSITIVE_ORDER);
		return found;
	}

	private static void scan(Path dir, int depth, List<String> found) {
		List<Path> children;
		try (Stream<Path> stream = Files.list(dir)) {
			children = stream.toList();
		} catch (IOException e) {
			return;
		}
		boolean avatar = depth > 0 && children.stream().anyMatch(p -> {
			String name = p.getFileName().toString();
			return name.equals("avatar.json") || name.endsWith(".bbmodel");
		});
		if (avatar) {
			found.add(folder().relativize(dir).toString().replace('\\', '/'));
		} else if (depth < 3) {
			children.stream().filter(Files::isDirectory).forEach(p -> scan(p, depth + 1, found));
		}
	}

	public static Avatar current() {
		if (Minecraft.getInstance().player == null) {
			return null;
		}
		return AvatarManager.getAvatarForPlayer(FiguraMod.getLocalPlayerUUID());
	}

	/** Puts the selected avatar on, and back on again after a world change. */
	public static void tick() {
		if (Minecraft.getInstance().player == null) {
			applied = "";
			return;
		}
		String selected = CosmeticMod.config().selectedAvatar;
		if (retry > 0) {
			retry--;
		}
		if (!selected.equals(applied)) {
			applied = selected;
			load(selected);
		} else if (!selected.isEmpty() && retry == 0) {
			Avatar avatar = current();
			if (avatar == null || avatar.nbt == null) {
				load(selected);
			}
		}
	}

	private static void load(String selected) {
		retry = 100;
		Action.CREATED.clear();
		if (selected.isEmpty()) {
			AvatarManager.loadLocalAvatar(null);
			return;
		}
		Path path = folder().resolve(selected);
		if (Files.isDirectory(path)) {
			AvatarManager.loadLocalAvatar(path);
		}
	}

	/** The outfit or skin switch among the actions the avatar's own script made, or null. */
	public static Action outfitAction() {
		Avatar avatar = current();
		if (avatar == null || avatar.luaRuntime == null || avatar.scriptError) {
			return null;
		}
		Action outfit = null;
		Action skin = null;
		for (Action action : Action.CREATED) {
			String title = firstLine(action).toLowerCase(Locale.ROOT);
			if (title.contains("page") || title.contains("back")
					|| action.leftClick == null && action.toggle == null) {
				continue; // opens another page instead of switching
			}
			if (title.contains("outfit")) {
				outfit = action;
			} else if (title.contains("skin:") || title.contains("change skin")) {
				skin = action;
			}
		}
		return outfit != null ? outfit : skin;
	}

	public static boolean hasOutfits() {
		return outfitAction() != null || textureSets().size() > 1;
	}

	/** Switches to the next outfit and returns what to call it, or null if this avatar has one look. */
	public static String nextOutfit() {
		Action action = outfitAction();
		if (action != null) {
			if (action.scroll != null) {
				action.mouseScroll(current(), -1); // highlight the next one
			}
			action.execute(current(), true); // and confirm it, as a left click would
			return firstLine(action);
		}
		return nextTextureSet();
	}

	private static String firstLine(Action action) {
		String title = action.getTitle();
		return title == null ? "" : title.split("\n", 2)[0];
	}

	private static Path outfitFolder() {
		return folder().resolve(CosmeticMod.config().selectedAvatar).resolve("outfits");
	}

	/** Alternate textures shipped as outfits/name/texture.png, plus the one the avatar came with. */
	private static List<String> textureSets() {
		List<String> sets = new ArrayList<>();
		if (CosmeticMod.config().selectedAvatar.isEmpty() || !Files.isRegularFile(outfitFolder().resolve("texture.png"))) {
			return sets;
		}
		try (Stream<Path> stream = Files.list(outfitFolder())) {
			stream.filter(dir -> Files.isRegularFile(dir.resolve("texture.png")))
				.map(dir -> dir.getFileName().toString()).sorted().forEach(sets::add);
		} catch (IOException e) {
			return sets;
		}
		sets.add(0, "default");
		return sets;
	}

	private static String nextTextureSet() {
		List<String> sets = textureSets();
		if (sets.size() < 2) {
			return null;
		}
		Path worn = outfitFolder().resolve("texture.png");
		Path original = outfitFolder().resolve("default.bak");
		try {
			if (!Files.exists(original)) {
				Files.copy(worn, original);
			}
			int current = 0;
			for (int i = 1; i < sets.size(); i++) {
				if (Files.mismatch(worn, outfitFolder().resolve(sets.get(i)).resolve("texture.png")) == -1) {
					current = i;
				}
			}
			String next = sets.get((current + 1) % sets.size());
			Path source = next.equals("default") ? original : outfitFolder().resolve(next).resolve("texture.png");
			Files.copy(source, worn, StandardCopyOption.REPLACE_EXISTING);
			load(CosmeticMod.config().selectedAvatar);
			return "Outfit: " + next;
		} catch (IOException e) {
			CosmeticMod.LOGGER.warn("Could not switch outfit", e);
			return null;
		}
	}
}
