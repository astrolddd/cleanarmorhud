package com.github.astrolddd.cleanhud.neoforge;

import com.github.astrolddd.cleanhud.CleanHud;
import com.github.astrolddd.cleanhud.CleanHudClient;
import com.github.astrolddd.cleanhud.screen.ArmorHudConfigScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;

@Mod(CleanHud.MOD_ID)
public final class CleanHudNeoForge {
	public CleanHudNeoForge(IEventBus modBus, ModContainer container) {
		CleanHud.init();
		if (FMLEnvironment.getDist() == Dist.CLIENT) {
			CleanHudClient.initCommon();
			container.registerExtensionPoint(IConfigScreenFactory.class, (mc, parent) -> new ArmorHudConfigScreen(parent));
			modBus.addListener(RegisterKeyMappingsEvent.class, event -> {
				KeyMapping.Category category = new KeyMapping.Category(CleanHudClient.CATEGORY_ID);
				event.registerCategory(category);
				CleanHudClient.OPEN_CONFIG_KEY = CleanHudClient.createOpenConfigKey(category);
				event.register(CleanHudClient.OPEN_CONFIG_KEY);
			});
			modBus.addListener(RegisterGuiLayersEvent.class, event ->
				event.registerAbove(VanillaGuiLayers.ARMOR_LEVEL, CleanHudClient.ARMOR_HUD_ID,
					(graphics, deltaTracker) -> CleanHudClient.renderArmorHud(graphics, deltaTracker))
			);
			NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> CleanHudClient.handleClientTick(Minecraft.getInstance()));
		}
	}
}
