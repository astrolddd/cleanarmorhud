package com.github.astrolddd.cleanhud.fabric;

import com.github.astrolddd.cleanhud.CleanHudClient;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;

public final class CleanHudFabricClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		CleanHudClient.OPEN_CONFIG_KEY = KeyMappingHelper.registerKeyMapping(
			CleanHudClient.createOpenConfigKey(KeyMapping.Category.register(CleanHudClient.CATEGORY_ID))
		);
		ClientTickEvents.END_CLIENT_TICK.register(CleanHudClient::handleClientTick);
		CleanHudClient.initCommon();
	}
}
