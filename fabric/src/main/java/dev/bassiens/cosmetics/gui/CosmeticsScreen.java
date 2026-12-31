package dev.bassiens.cosmetics.gui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.bassiens.cosmetics.CosmeticMod;
import dev.bassiens.cosmetics.avatar.Wardrobe;
import dev.bassiens.cosmetics.config.Configs;
import dev.bassiens.cosmetics.cosmetic.Cosmetic;
import dev.bassiens.cosmetics.cosmetic.Palette;
import dev.bassiens.cosmetics.library.Entry;
import dev.bassiens.cosmetics.library.Library;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import org.figuramc.figura.model.rendering.EntityRenderMode;
import org.figuramc.figura.utils.ui.UIHelper;
import org.joml.Vector3f;

import java.util.List;

/** The wardrobe: equip cosmetics on the left, see them on your player on the right. */
public final class CosmeticsScreen extends Screen {
	private static final int PANEL_WIDTH = 340;
	private static final int PANEL_HEIGHT = 224;
	private static final int CARD = 40;
	private static final int COLUMNS = 5;
	private static final String[][] TABS = {{"hat", "Hats"}, {"wings", "Wings"}, {"pet", "Pets"}, {"extra", "Extra"}, {"avatar", "Skins"}};
	private static final int ACCENT = 0xFF8E4FD0;

	private final KeyMapping openKey;
	private int left;
	private int top;
	private float tilt = -10;
	private float turn = 30;
	private boolean outfitShown;
	private final Screen parent;
	private static String tab = "hat";
	private static int page;

	public CosmeticsScreen(KeyMapping openKey, Screen parent) {
		super(Component.literal("Cosmetics"));
		this.openKey = openKey;
		this.parent = parent;
	}

	@Override
	public void onClose() {
		minecraft.setScreen(parent);
	}

	@Override
	protected void init() {
		Configs config = CosmeticMod.config();
		left = (width - PANEL_WIDTH) / 2;
		top = (height - PANEL_HEIGHT) / 2;

		int tabX = left + 8;
		for (String[] entry : TABS) {
			Button button = Button.builder(Component.literal(entry[1]), pressed -> {
				tab = entry[0];
				rebuildWidgets();
			}).bounds(tabX, top + 24, 39, 18).build();
			button.active = !tab.equals(entry[0]);
			addRenderableWidget(button);
			tabX += 40;
		}

		if (tab.equals("avatar")) {
			addAvatarButtons(config);
		}

		if (tab.equals("extra")) {
			int y = top + 48;
			for (Cosmetic cosmetic : Cosmetic.values()) {
				addRenderableWidget(Button.builder(equipLabel(cosmetic), button -> {
					config.toggle(cosmetic);
					button.setMessage(equipLabel(cosmetic));
				}).bounds(left + 8, y, 132, 20).build());
				addRenderableWidget(Button.builder(colorLabel(cosmetic), button -> {
					config.nextColor(cosmetic);
					button.setMessage(colorLabel(cosmetic));
				}).bounds(left + 144, y, 62, 20).build());
				y += 24;
			}
		}

		int bottom = top + PANEL_HEIGHT - 48;
		if (tab.equals("avatar")) {
			String[] pieces = {"Helm", "Chest", "Legs", "Boots"};
			for (int i = 0; i < pieces.length; i++) {
				int piece = i;
				addRenderableWidget(Button.builder(Component.literal((config.showArmor[i] ? "§a" : "§7") + pieces[i]), button -> {
					config.showArmor[piece] = !config.showArmor[piece];
					rebuildWidgets();
				}).bounds(left + 8 + i * 50, bottom, 48, 20).build());
			}
			addRenderableWidget(Button.builder(Component.literal("Armor: grey = hidden"), button -> {})
				.bounds(left + 8, bottom + 22, 97, 20).build()).active = false;
		}
		if (!tab.equals("avatar")) {
			addRenderableWidget(Button.builder(jiggleLabel(), button -> {
				config.jigglePhysics = !config.jigglePhysics;
				button.setMessage(jiggleLabel());
			}).bounds(left + 8, bottom, 97, 20).build());
			addRenderableWidget(new StrengthSlider(left + 109, bottom, 97, 20));
			addRenderableWidget(Button.builder(Component.literal("Shake"), button -> CosmeticMod.physics().shake())
				.bounds(left + 8, bottom + 22, 97, 20).build());
		}
		addRenderableWidget(Button.builder(Component.literal("Done"), button -> onClose())
			.bounds(left + 109, bottom + 22, 97, 20).build());
	}

	@Override
	public void tick() {
		// the skin's scripts finish loading a moment after it is picked
		if (tab.equals("avatar") && outfitShown != Wardrobe.hasOutfits()) {
			rebuildWidgets();
		}
	}

	/** Whole skins found in cosmetics/avatars; clicking the worn one takes it off. */
	private void addAvatarButtons(Configs config) {
		List<String> avatars = Wardrobe.list();
		int pages = Math.max(1, (avatars.size() + 5) / 6);
		page = Math.floorMod(page, pages);
		for (int i = page * 6; i < Math.min(avatars.size(), page * 6 + 6); i++) {
			String id = avatars.get(i);
			String name = id.substring(id.lastIndexOf('/') + 1);
			boolean worn = id.equals(config.selectedAvatar);
			int slot = i - page * 6;
			addRenderableWidget(Button.builder(
				Component.literal((worn ? "§a" : "") + font.plainSubstrByWidth(name, 88)), button -> {
					config.selectedAvatar = worn ? "" : id;
					rebuildWidgets();
				}).bounds(left + 8 + (slot % 2) * 101, top + 46 + (slot / 2) * 22, 97, 20).build());
		}
		outfitShown = Wardrobe.hasOutfits();
		if (outfitShown) {
			addRenderableWidget(Button.builder(Component.literal("Switch outfit  (Shift + \\)"), button -> CosmeticMod.switchOutfit())
				.bounds(left + 8, top + 114, 198, 20).build());
		}
		int y = top + 140;
		addRenderableWidget(Button.builder(Component.literal("<"), button -> {
			page--;
			rebuildWidgets();
		}).bounds(left + 8, y, 24, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Open skins folder"),
			button -> Util.getPlatform().openPath(Wardrobe.folder())).bounds(left + 36, y, 142, 20).build());
		addRenderableWidget(Button.builder(Component.literal(">"), button -> {
			page++;
			rebuildWidgets();
		}).bounds(left + 182, y, 24, 20).build());
	}

	/** Bundled cosmetics of the open tab, in grid order. */
	private List<Entry> shown() {
		return Library.entries().stream().filter(entry -> entry.kind().equals(tab)).toList();
	}

	private Entry cardAt(double x, double y) {
		List<Entry> entries = shown();
		for (int i = 0; i < entries.size(); i++) {
			int cardX = left + 8 + (i % COLUMNS) * CARD;
			int cardY = top + 46 + (i / COLUMNS) * CARD;
			if (x >= cardX && x < cardX + CARD - 2 && y >= cardY && y < cardY + CARD - 2) {
				return entries.get(i);
			}
		}
		return null;
	}

	private void renderCards(GuiGraphics graphics, int mouseX, int mouseY) {
		List<Entry> entries = shown();
		Entry hovered = cardAt(mouseX, mouseY);
		for (int i = 0; i < entries.size(); i++) {
			Entry entry = entries.get(i);
			int x = left + 8 + (i % COLUMNS) * CARD;
			int y = top + 46 + (i / COLUMNS) * CARD;
			boolean worn = CosmeticMod.config().selected(entry.kind()) == entry.id();
			graphics.fill(x, y, x + CARD - 2, y + CARD - 2, worn ? ACCENT : entry.equals(hovered) ? 0x60FFFFFF : 0x30FFFFFF);
			graphics.blit(RenderPipelines.GUI_TEXTURED, Library.preview(entry.id()), x + 2, y + 2, 0, 0,
				CARD - 6, CARD - 6, 64, 64, 64, 64);
		}
		if (hovered != null) {
			graphics.drawString(font, hovered.name(), left + 80, top + 10, 0xFFFFFFFF);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		Entry entry = cardAt(event.x(), event.y());
		if (entry != null && event.button() == 0) {
			CosmeticMod.config().toggle(entry.kind(), entry.id());
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		graphics.fill(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, 0xE0141018);
		graphics.fill(left, top, left + PANEL_WIDTH, top + 2, ACCENT);
		graphics.fill(left + 210, top + 10, left + PANEL_WIDTH - 8, top + PANEL_HEIGHT - 8, 0x60000000);
		graphics.drawString(font, title, left + 8, top + 10, 0xFFFFFFFF);
		super.render(graphics, mouseX, mouseY, partialTick);
		renderCards(graphics, mouseX, mouseY);

		renderPreview(graphics, partialTick);
		graphics.drawCenteredString(font, minecraft.player == null ? "Join a world to preview" : "Drag to turn", left + 271, top + PANEL_HEIGHT - 20, 0xFFA0A0A0);
	}

	private void renderPreview(GuiGraphics graphics, float partialTick) {
		LocalPlayer player = minecraft.player;
		if (player == null) {
			return;
		}
		int x1 = left + 210;
		int x2 = left + PANEL_WIDTH - 8;
		int y1 = top + 10;
		int y2 = top + PANEL_HEIGHT - 22;
		UIHelper.drawEntity((x1 + x2) / 2f, y2 - 24, 55, tilt, turn, player, graphics, new Vector3f(),
			EntityRenderMode.FIGURA_GUI, x1, y1, x2, y2);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
		if (event.x() >= left + 210) {
			turn += (float) dragX * 2;
			tilt = Math.max(-35, Math.min(35, tilt - (float) dragY));
			return true;
		}
		return super.mouseDragged(event, dragX, dragY);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (openKey.matches(event)) {
			if (event.hasShiftDown()) {
				CosmeticMod.switchOutfit();
			} else {
				onClose();
			}
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void removed() {
		CosmeticMod.saveConfig();
	}

	@Override
	public boolean isPauseScreen() {
		return false; // physics keeps ticking behind the menu
	}

	private static Component equipLabel(Cosmetic cosmetic) {
		boolean on = CosmeticMod.config().isEquipped(cosmetic);
		return Component.literal(cosmetic.title + (on ? ": §aON" : ": §7OFF"));
	}

	private static Component colorLabel(Cosmetic cosmetic) {
		return Component.literal(Palette.NAMES[CosmeticMod.config().colorIndex(cosmetic)]);
	}

	private static Component jiggleLabel() {
		return Component.literal("Jiggle: " + (CosmeticMod.config().jigglePhysics ? "§aON" : "§7OFF"));
	}

	/** Jiggle strength from 0% to 200%. */
	private static final class StrengthSlider extends AbstractSliderButton {
		StrengthSlider(int x, int y, int width, int height) {
			super(x, y, width, height, Component.empty(), CosmeticMod.config().jiggleStrength / 2.0);
			updateMessage();
		}

		@Override
		protected void updateMessage() {
			setMessage(Component.literal("Power: " + Math.round(value * 200) + "%"));
		}

		@Override
		protected void applyValue() {
			CosmeticMod.config().jiggleStrength = (float) (value * 2);
		}
	}
}
