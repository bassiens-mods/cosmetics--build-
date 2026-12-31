package dev.bassiens.cosmetics.compat;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import dev.bassiens.cosmetics.CosmeticMod;
import dev.bassiens.cosmetics.gui.CosmeticsScreen;

/** Only loaded when Mod Menu is installed. */
public final class ModMenuIntegration implements ModMenuApi {
	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return parent -> new CosmeticsScreen(CosmeticMod.openKey(), parent);
	}
}
