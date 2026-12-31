package com.github.astrolddd.cleanhud;

import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Overlay;
import net.minecraft.client.gui.screens.Screen;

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

	public static RenderTarget getMainRenderTarget(Minecraft client) {
		return client.getMainRenderTarget();
	}
}
