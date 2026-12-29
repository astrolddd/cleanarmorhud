package com.github.astrolddd.cleanhud.mixin;

import com.github.astrolddd.cleanhud.config.ConfigManager;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public class GuiMixin {
	@Inject(method = "renderArmor", at = @At("HEAD"), cancellable = true)
	private static void cleanhud$hideVanillaArmor(GuiGraphics guiGraphics, Player player, int i, int j, int k, int l, CallbackInfo ci) {
		if (ConfigManager.get() != null && ConfigManager.get().hideVanillaArmorBar) {
			ci.cancel();
		}
	}
}
