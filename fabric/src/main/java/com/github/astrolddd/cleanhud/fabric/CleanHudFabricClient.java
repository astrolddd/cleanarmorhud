package com.github.astrolddd.cleanhud.fabric;

import com.github.astrolddd.cleanhud.CleanHudClient;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.KeyMapping;

public final class CleanHudFabricClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		CleanHudClient.OPEN_CONFIG_KEY = KeyBindingHelper.registerKeyBinding(
			CleanHudClient.createOpenConfigKey(KeyMapping.Category.register(CleanHudClient.CATEGORY_ID))
		);
		HudRenderCallback.EVENT.register((graphics, delta) -> CleanHudClient.renderArmorHud(graphics, delta));
		ClientTickEvents.END_CLIENT_TICK.register(CleanHudClient::handleClientTick);
		CleanHudClient.initCommon();
	}
}
