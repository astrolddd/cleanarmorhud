package com.github.astrolddd.cleanhud.fabric;

import com.github.astrolddd.cleanhud.CleanHud;
import net.fabricmc.api.ModInitializer;

public final class CleanHudFabricMod implements ModInitializer {
	@Override
	public void onInitialize() {
		CleanHud.init();
	}
}
