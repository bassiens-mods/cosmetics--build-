package dev.bassiens.cosmetics.mixin;

import dev.bassiens.cosmetics.CosmeticMod;
import dev.bassiens.cosmetics.config.Configs;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** While a skin is worn, your own armor is left out of what gets drawn. */
@Mixin(AvatarRenderer.class)
public class ArmorVisibilityMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
	private void cosmetics$hideArmor(Avatar entity, AvatarRenderState state, float partialTick, CallbackInfo ci) {
		Configs config = CosmeticMod.config();
		if (entity != Minecraft.getInstance().player || config.selectedAvatar.isEmpty()) {
			return;
		}
		boolean[] show = config.showArmor;
		if (!show[0]) {
			state.headEquipment = ItemStack.EMPTY;
		}
		if (!show[1] && !state.chestEquipment.has(DataComponents.GLIDER)) { // keep elytra
			state.chestEquipment = ItemStack.EMPTY;
		}
		if (!show[2]) {
			state.legsEquipment = ItemStack.EMPTY;
		}
		if (!show[3]) {
			state.feetEquipment = ItemStack.EMPTY;
		}
	}
}
