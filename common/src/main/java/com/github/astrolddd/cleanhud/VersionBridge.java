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
		return client != null ? client.screen : null;
	}

	public static Overlay getOverlay(Minecraft client) {
		return client != null ? client.getOverlay() : null;
	}

	public static void setScreen(Minecraft client, Screen screen) {
		if (client != null) {
			client.setScreen(screen);
		}
	}

	public static boolean isHudHidden(Minecraft client) {
		return client == null || client.options == null || client.options.hideGui;
	}

	public static RenderTarget getMainRenderTarget(Minecraft client) {
		return client.getMainRenderTarget();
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
}
