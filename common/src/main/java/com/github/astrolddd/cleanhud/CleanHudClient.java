package com.github.astrolddd.cleanhud;

import com.astrolddd.vanadium.hub.ModHub;
import com.github.astrolddd.cleanhud.config.ConfigManager;
import com.github.astrolddd.cleanhud.config.ArmorHudConfig;
import com.github.astrolddd.cleanhud.hud.ArmorHudRenderer;
import com.github.astrolddd.cleanhud.screen.ArmorHudConfigScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class CleanHudClient {
	public static final Identifier ARMOR_HUD_ID = Identifier.fromNamespaceAndPath(CleanHud.MOD_ID, "armor_hud");
	public static final Identifier CATEGORY_ID = Identifier.fromNamespaceAndPath(CleanHud.MOD_ID, "cleanhud");
	public static KeyMapping OPEN_CONFIG_KEY;
	private static int remainingBurstSounds = 0;
	private static long nextBurstTimeMillis = 0L;
	private static long burstIntervalMillis = 1000L;

	public static KeyMapping createOpenConfigKey(KeyMapping.Category category) {
		return VersionBridge.createOpenConfigKey(category);
	}

	public static void initCommon() {
		ConfigManager.load();
		ModHub.register(CleanHud.MOD_ID, "CleanArmorHUD", ArmorHudConfigScreen::new);

		CleanHud.LOGGER.info("CleanHud client initialized");
	}

	public static void triggerWarningSoundBurst(int count, float intervalSeconds) {
		Minecraft client = Minecraft.getInstance();
		if (client == null) return;
		int clampedCount = Math.clamp(count, 1, 99);
		long intervalMs = Math.max(100L, Math.round(intervalSeconds * 1000.0f));
		VersionBridge.playItemBreakSound(client);
		remainingBurstSounds = clampedCount - 1;
		burstIntervalMillis = intervalMs;
		nextBurstTimeMillis = System.currentTimeMillis() + intervalMs;
	}

	private static void tickWarningSoundBurst(Minecraft client) {
		if (remainingBurstSounds <= 0) {
			return;
		}
		long now = System.currentTimeMillis();
		if (now >= nextBurstTimeMillis) {
			VersionBridge.playItemBreakSound(client);
			remainingBurstSounds--;
			nextBurstTimeMillis = now + burstIntervalMillis;
		}
	}

	public static void handleClientTick(Minecraft client) {
		if (OPEN_CONFIG_KEY != null) {
			while (OPEN_CONFIG_KEY.consumeClick()) {
				if (client.player != null) {
					com.astrolddd.vanadium.screen.BaseConfigScreen.openScreen(client, new ArmorHudConfigScreen());
				}
			}
		}
		tickWarningSoundBurst(client);
	}

	public static void renderArmorHud(GuiGraphicsExtractor graphics, net.minecraft.client.DeltaTracker tickCounter) {
		renderArmorHud(graphics);
	}

	public static void renderArmorHud(GuiGraphicsExtractor graphics) {
		Minecraft client = Minecraft.getInstance();
		ArmorHudConfig config = ConfigManager.get();
		if (client.player == null || (config.hideInSpectator && client.player.isSpectator()) || VersionBridge.isHudHidden(client)
			|| VersionBridge.getScreen(client) instanceof com.github.astrolddd.cleanhud.screen.HudRepositionScreen
			|| VersionBridge.getScreen(client) instanceof com.astrolddd.vanadium.hud.HudLayoutScreen) {
			return;
		}

		List<ItemStack> armor = ArmorHudRenderer.collectArmorStacks(client.player);
		ArmorHudRenderer.render(graphics, config, armor, graphics.guiWidth(), graphics.guiHeight());
	}
}
