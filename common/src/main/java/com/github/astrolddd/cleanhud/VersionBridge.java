package com.github.astrolddd.cleanhud;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Overlay;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

public final class VersionBridge {
	private VersionBridge() {}

	public static Screen getScreen(Minecraft client) {
		return client != null && client.gui != null ? client.gui.screen() : null;
	}

	public static Overlay getOverlay(Minecraft client) {
		return client != null && client.gui != null ? client.gui.overlay() : null;
	}

	public static void setScreen(Minecraft client, Screen screen) {
		if (client != null) {
			client.setScreenAndShow(screen);
		}
	}

	public static boolean isHudHidden(Minecraft client) {
		return client == null || client.gui == null || client.gui.hud == null || client.gui.hud.isHidden();
	}

	public static RenderTarget getMainRenderTarget(Minecraft client) {
		return client.gameRenderer.mainRenderTarget();
	}

	public static KeyMapping createOpenConfigKey(KeyMapping.Category category) {
		return new KeyMapping(
			"key.cleanhud.open_config",
			InputConstants.Type.KEYSYM,
			InputConstants.KEY_H,
			category
		);
	}

	public static void playItemBreakSound(Minecraft client) {
		client.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.ITEM_BREAK, 1.0F));
	}

	public static net.minecraft.world.item.ItemStack firstChargedProjectile(net.minecraft.world.item.component.ChargedProjectiles charged) {
		if (charged == null || charged.isEmpty()) return net.minecraft.world.item.ItemStack.EMPTY;
		java.util.List<net.minecraft.world.item.ItemStack> list = charged.itemCopies(); return list.isEmpty() ? net.minecraft.world.item.ItemStack.EMPTY : list.get(0);
	}
}
