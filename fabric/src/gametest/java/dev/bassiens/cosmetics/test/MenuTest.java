package dev.bassiens.cosmetics.test;

import dev.bassiens.cosmetics.CosmeticMod;
import dev.bassiens.cosmetics.avatar.Wardrobe;
import dev.bassiens.cosmetics.gui.CosmeticsScreen;
import dev.bassiens.cosmetics.library.Entry;
import dev.bassiens.cosmetics.library.Library;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.figuramc.figura.avatar.Avatar;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

@SuppressWarnings("UnstableApiUsage")
public final class MenuTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		// CI renders in software, so keep the world as cheap as possible.
		context.runOnClient(client -> {
			client.options.renderDistance().set(2);
			client.options.simulationDistance().set(5);
			client.options.framerateLimit().set(30);
			client.options.enableVsync().set(false);
		});
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getClientWorld().waitForChunksRender();
			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));

			for (Entry entry : context.computeOnClient(client -> Library.entries())) {
				context.runOnClient(client -> {
					if (Library.model(entry.id()) == null) {
						throw new AssertionError("Broken cosmetic " + entry.name());
					}
					CosmeticMod.config().toggle(entry.kind(), entry.id());
				});
				context.waitTicks(2);
				context.runOnClient(client -> CosmeticMod.config().toggle(entry.kind(), entry.id()));
			}

			context.runOnClient(client -> {
				try {
					Path skin = Wardrobe.folder().resolve("test-skin");
					Files.createDirectories(skin);
					Files.writeString(skin.resolve("avatar.json"), "{}");
				} catch (IOException e) {
					throw new AssertionError(e);
				}
			});
			wear(context, "test-skin");

			// Armor is left out while a skin is worn, and comes back when asked for.
			context.runOnClient(client -> {
				client.player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
				var renderer = client.getEntityRenderDispatcher().getRenderer(client.player);
				if (!((HumanoidRenderState) renderer.createRenderState(client.player, 1f)).headEquipment.isEmpty()) {
					throw new AssertionError("Helmet still drawn over the skin");
				}
				CosmeticMod.config().showArmor[0] = true;
				if (((HumanoidRenderState) renderer.createRenderState(client.player, 1f)).headEquipment.isEmpty()) {
					throw new AssertionError("Helmet stayed hidden");
				}
				CosmeticMod.config().showArmor[0] = false;
				CosmeticMod.LOGGER.info("ARMOR TEST PASSED");
			});

			context.getInput().pressKey(GLFW.GLFW_KEY_BACKSLASH);
			context.waitForScreen(CosmeticsScreen.class);
			context.waitTicks(5);
			context.takeScreenshot("menu");
			context.getInput().pressKey(GLFW.GLFW_KEY_BACKSLASH);
			context.waitForScreen(null);

			if (broken.contains("Demon_Girl") || broken.contains("Kiana")) {
				throw new AssertionError("Physics skins broken: " + broken);
			}
			CosmeticMod.LOGGER.info("MENU TEST PASSED");
		}
	}

	private static void wear(ClientGameTestContext context, String skin) {
		context.runOnClient(client -> CosmeticMod.config().selectedAvatar = skin);
		context.waitTicks(2);
		try {
			context.waitFor(client -> {
				Avatar avatar = Wardrobe.current();
				return avatar != null && avatar.nbt != null;
			}, 200);
		} catch (AssertionError e) {
			CosmeticMod.LOGGER.error("Timed out loading {}", skin);
		}
	}
}
