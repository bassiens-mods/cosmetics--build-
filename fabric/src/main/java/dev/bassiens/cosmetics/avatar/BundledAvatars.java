package dev.bassiens.cosmetics.avatar;

import dev.bassiens.cosmetics.CosmeticMod;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.HashSet;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** Copies the avatars shipped in the jar into the avatar folder, once each. */
public final class BundledAvatars {
	private BundledAvatars() {}

	/**
	 * Never overwrites an existing folder, so edits survive updates. Names already installed are
	 * remembered, so a deleted avatar does not come back.
	 */
	public static void install(Path folder) {
		try (InputStream resource = BundledAvatars.class.getResourceAsStream("/assets/cosmetics/avatars.zip")) {
			if (resource == null) {
				return;
			}
			Files.createDirectories(folder);
			Path marker = folder.resolve(".installed");
			Set<String> done = Files.exists(marker)
				? new HashSet<>(Files.readAllLines(marker, StandardCharsets.UTF_8)) : new HashSet<>();
			Set<String> adding = new HashSet<>();
			Set<String> skipped = new HashSet<>(done);
			ZipInputStream zip = new ZipInputStream(resource, StandardCharsets.UTF_8);
			for (ZipEntry entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
				String name = entry.getName();
				int slash = name.indexOf('/');
				if (entry.isDirectory() || slash <= 0) {
					continue;
				}
				String avatar = name.substring(0, slash);
				if (skipped.contains(avatar)) {
					continue;
				}
				if (!adding.contains(avatar)) {
					if (Files.exists(folder.resolve(avatar))) {
						skipped.add(avatar);
						continue;
					}
					adding.add(avatar);
				}
				Path target = folder.resolve(name).normalize();
				if (!target.startsWith(folder.normalize())) {
					continue;
				}
				Files.createDirectories(target.getParent());
				Files.copy(zip, target, StandardCopyOption.REPLACE_EXISTING);
			}
			Files.write(marker, adding, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
			CosmeticMod.LOGGER.info("Installed {} bundled avatars", adding.size());
		} catch (IOException e) {
			CosmeticMod.LOGGER.warn("Could not install the bundled avatars", e);
		}
	}
}
