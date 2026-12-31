package dev.bassiens.cosmetics;

import com.mojang.blaze3d.platform.InputConstants;
import dev.bassiens.cosmetics.avatar.BundledAvatars;
import dev.bassiens.cosmetics.avatar.Wardrobe;
import dev.bassiens.cosmetics.config.Configs;
import dev.bassiens.cosmetics.cosmetic.CosmeticsLayer;
import dev.bassiens.cosmetics.gui.CosmeticsScreen;
import dev.bassiens.cosmetics.physics.PlayerPhysics;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;

public final class CosmeticMod implements ClientModInitializer {
	public static final String MOD_ID = "cosmetics";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static final PlayerPhysics PHYSICS = new PlayerPhysics();

	private static Configs config;
	private static Path configFile;
	private static KeyMapping openKey;

	@Override
	public void onInitializeClient() {
		FabricLoader loader = FabricLoader.getInstance();
		configFile = loader.getConfigDir().resolve("cosmetics.json");
		config = Configs.load(configFile);

		BundledAvatars.install(loader.getGameDir().resolve("figura").resolve("avatars"));

		KeyMapping.Category category =
			KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "main"));
		KeyMapping openMenu = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.cosmetics.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_BACKSLASH, category));

		openKey = openMenu;

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (openMenu.consumeClick()) {
				if (client.screen == null && client.player != null) {
					if (client.hasShiftDown()) {
						switchOutfit();
					} else {
						client.setScreen(new CosmeticsScreen(openMenu, null));
					}
				}
			}
			Wardrobe.tick();
			if (client.player == null) {
				PHYSICS.reset();
			} else if (!client.isPaused()) {
				if (config.jigglePhysics) {
					PHYSICS.tick(client.player, config.jiggleStrength);
				} else {
					PHYSICS.reset();
				}
			}
		});

		LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
			if (renderer instanceof AvatarRenderer<?> avatar) {
				helper.register(new CosmeticsLayer(avatar));
			}
		});

		LOGGER.info("Cosmetics loaded");
	}

	/** Shift + the menu key, or the menu button. */
	public static void switchOutfit() {
		String name = Wardrobe.nextOutfit();
		if (Minecraft.getInstance().player != null) {
			Minecraft.getInstance().player.displayClientMessage(
				Component.literal(name == null ? "This skin has no other outfit" : name), true);
		}
	}

	public static Configs config() {
		return config;
	}

	public static KeyMapping openKey() {
		return openKey;
	}

	public static void saveConfig() {
		config.save(configFile);
	}

	public static PlayerPhysics physics() {
		return PHYSICS;
	}
}
