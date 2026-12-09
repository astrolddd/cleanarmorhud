package com.github.astrolddd.cleanhud.test;

import com.astrolddd.vanadium.hud.HudElement;
import com.astrolddd.vanadium.hud.HudLayoutScreen;
import com.astrolddd.vanadium.hud.HudRect;
import com.astrolddd.vanadium.theme.UiTheme;
import com.github.astrolddd.cleanhud.config.ArmorHudConfig;
import com.github.astrolddd.cleanhud.config.ConfigManager;
import com.github.astrolddd.cleanhud.config.DurabilityMode;
import com.github.astrolddd.cleanhud.config.DurabilityTextPosition;
import com.github.astrolddd.cleanhud.config.HudAlignment;
import com.github.astrolddd.cleanhud.config.MainHandPosition;
import com.github.astrolddd.cleanhud.config.WarningPosition;
import com.github.astrolddd.cleanhud.hud.ArmorHudRenderer;
import com.github.astrolddd.cleanhud.screen.ArmorHudConfigScreen;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class CleanHudAutoTestRunner {
	private static final Logger LOGGER = LoggerFactory.getLogger("CleanHudAutoTest");

	private static boolean running = false;
	private static boolean ready = false;
	private static boolean capturing = false;
	private static int step = 0;
	private static int stepTicks = 0;
	private static int failures = 0;
	private static ArmorHudConfigScreen configScreen = null;
	private static HudLayoutScreen layoutScreen = null;
	private static ArmorHudConfig layoutConfig = null;

	public static void init() {
		LOGGER.info("[AUTOTEST] Clean HUD 26.3-exp autonomous test harness initialized!");
		running = true;
		ready = false;
		capturing = false;
		step = 0;
		stepTicks = 0;
		failures = 0;
	}

	public static boolean isRunning() {
		return running;
	}

	private static void check(String name, boolean condition, String detail) {
		if (condition) {
			LOGGER.info("[AUTOTEST PASS] {}: {}", name, detail);
		} else {
			failures++;
			LOGGER.error("[AUTOTEST FAIL] {}: {}", name, detail);
		}
	}

	private static void runProgrammaticAssertions() {
		// 1. Verify bundled Vanadium Quicksand font resolves (Fabric API resource loader active)
		FontDescription fontDesc = UiTheme.getFontDesc();
		boolean isQuicksand = fontDesc instanceof FontDescription.Resource res
			&& "vanadium".equals(res.id().getNamespace())
			&& res.id().getPath().startsWith("quicksand");
		check("QUICKSAND_FONT_ACTIVE", isQuicksand, "fontDesc=" + fontDesc);

		// 2. Config copy / equals / validate / apply / JSON round-trip
		ArmorHudConfig backup = ConfigManager.get().copy();
		try {
			ArmorHudConfig a = new ArmorHudConfig();
			a.durabilityMode = DurabilityMode.CURRENT_MAX;
			a.hideWhenFullDurability = true;
			a.showStackCount = false;
			a.countMatchingInventoryItems = true;
			a.pulseLowDurabilityIcon = true;
			a.pulseSpeed = 2.2f;
			a.showHelmet = false;
			a.showChestplate = true;
			a.showLeggings = false;
			a.showBoots = true;
			a.customDurabilityColors = true;
			a.thresholdHigh = 75;
			a.thresholdMedium = 50;
			a.thresholdLow = 25;
			a.colorHigh = 0xFF00E5FF;
			a.colorMedium = 0xFFFF00FF;
			a.colorLow = 0xFFFFFF00;
			a.colorCritical = 0xFFAA00FF;

			ArmorHudConfig b = a.copy();
			check("CONFIG_COPY_EQUALS", a.equals(b), "copy equals original across all new fields");

			b.thresholdLow = 60;
			b.thresholdMedium = 40;
			b.thresholdHigh = 20;
			b.colorHigh = 0x00123456;
			b.colorCritical = 0;
			b.pulseSpeed = 9.0f;
			b.validate();
			check("CONFIG_VALIDATE_ORDER_AND_COLORS",
				b.thresholdLow == 60
					&& b.thresholdMedium == 61
					&& b.thresholdHigh == 62
					&& b.colorHigh == 0xFF123456
					&& b.colorCritical == 0xFFFF3B3B
					&& Float.compare(b.pulseSpeed, 3.0f) == 0,
				"low=" + b.thresholdLow + " med=" + b.thresholdMedium + " high=" + b.thresholdHigh
					+ " colorHigh=0x" + Integer.toHexString(b.colorHigh));

			ConfigManager.get().apply(a);
			ConfigManager.save();
			ConfigManager.get().apply(new ArmorHudConfig());
			ConfigManager.load();
			ArmorHudConfig reloaded = ConfigManager.get().copy();
			check("CONFIG_JSON_PERSISTENCE", a.equals(reloaded), "reloaded matches saved custom config");

			// 3. Durability formatting + color threshold checks
			ItemStack sampleChest = createDamagedItem(Items.DIAMOND_CHESTPLATE, 528, 0.81818f);
			int expectedRem = 528 - sampleChest.getDamageValue();
			check("FORMAT_CURRENT_MAX", (expectedRem + "/528").equals(ArmorHudRenderer.formatDurability(sampleChest, DurabilityMode.CURRENT_MAX)),
				"formatted=" + ArmorHudRenderer.formatDurability(sampleChest, DurabilityMode.CURRENT_MAX));
			check("FORMAT_NONE", "".equals(ArmorHudRenderer.formatDurability(sampleChest, DurabilityMode.NONE)), "empty when NONE");

			ArmorHudConfig colorCfg = new ArmorHudConfig();
			colorCfg.customDurabilityColors = true;
			colorCfg.thresholdHigh = 60;
			colorCfg.thresholdMedium = 40;
			colorCfg.thresholdLow = 20;
			colorCfg.colorHigh = 0xFF00E5FF;
			colorCfg.colorMedium = 0xFFFF00FF;
			colorCfg.colorLow = 0xFFFFFF00;
			colorCfg.colorCritical = 0xFFAA00FF;
			check("COLOR_CUSTOM_TIERS",
				ArmorHudRenderer.resolveDurabilityColor(colorCfg, 0.70f) == 0xFF00E5FF
					&& ArmorHudRenderer.resolveDurabilityColor(colorCfg, 0.50f) == 0xFFFF00FF
					&& ArmorHudRenderer.resolveDurabilityColor(colorCfg, 0.30f) == 0xFFFFFF00
					&& ArmorHudRenderer.resolveDurabilityColor(colorCfg, 0.10f) == 0xFFAA00FF,
				"high/med/low/critical custom colors resolved");
		} finally {
			ConfigManager.get().apply(backup);
			ConfigManager.save();
		}
	}

	public static void tick(Minecraft client) {
		if (!running || capturing) return;

		if (!ready) {
			var cur = client.gui.screen();
			if (cur != null && cur.getClass().getSimpleName().contains("AccessibilityOnboarding")) {
				cur.onClose();
				return;
			}
			if (cur instanceof net.minecraft.client.gui.screens.TitleScreen && client.gui.overlay() == null) {
				ready = true;
				LOGGER.info("[AUTOTEST] TitleScreen reached! Running assertions and screenshot stages...");
				runProgrammaticAssertions();
				step = 1;
				stepTicks = 0;
			} else {
				return;
			}
		}

		stepTicks++;

		switch (step) {
			case 1 -> {
				if (stepTicks == 2) {
					UiTheme.setModernStyle(false);
					UiTheme.setDarkMode(false);
					ConfigManager.get().darkTheme = false;
					configScreen = new ArmorHudConfigScreen();
					client.setScreenAndShow(configScreen);
				} else if (stepTicks == 15) {
					capture(client, "01_config_layout_classic_light.png", () -> {
						step = 2;
						stepTicks = 0;
					});
				}
			}
			case 2 -> {
				if (stepTicks == 2) {
					UiTheme.setModernStyle(true);
					UiTheme.setDarkMode(true);
					configScreen.rebuildTabs();
					configScreen.switchTab(0);
				} else if (stepTicks == 12) {
					capture(client, "02_config_layout_modern_dark.png", () -> {
						configScreen.mouseScrolled(configScreen.width / 2.0, configScreen.height / 2.0, 0.0, -24.0);
						step = 24;
						stepTicks = 0;
					});
				}
			}
			case 24 -> {
				if (stepTicks == 10) {
					capture(client, "02b_config_layout_armor_slots.png", () -> {
						step = 3;
						stepTicks = 0;
					});
				}
			}
			case 3 -> {
				if (stepTicks == 2) {
					UiTheme.setModernStyle(true);
					UiTheme.setDarkMode(false);
					ArmorHudConfig prev = ConfigManager.get().copy();
					ConfigManager.get().durabilityMode = DurabilityMode.CURRENT_MAX;
					ConfigManager.get().hideWhenFullDurability = true;
					ConfigManager.get().customDurabilityColors = true;
					configScreen = new ArmorHudConfigScreen();
					client.setScreenAndShow(configScreen);
					configScreen.switchTab(1);
					ConfigManager.get().apply(prev);
				} else if (stepTicks == 15) {
					capture(client, "03_config_durability_top.png", () -> {
						step = 4;
						stepTicks = 0;
					});
				}
			}
			case 4 -> {
				if (stepTicks == 2) {
					configScreen.mouseScrolled(configScreen.width / 2.0, configScreen.height / 2.0, 0.0, -30.0);
				} else if (stepTicks == 12) {
					capture(client, "04_config_durability_colors.png", () -> {
						step = 5;
						stepTicks = 0;
					});
				}
			}
			case 5 -> {
				if (stepTicks == 2) {
					configScreen.openColorPickerForTest("High Durability Color", 0xFF00E5FF, c -> {});
				} else if (stepTicks == 14) {
					capture(client, "05_config_color_picker_open.png", () -> {
						step = 6;
						stepTicks = 0;
					});
				}
			}
			case 6 -> {
				if (stepTicks == 2) {
					configScreen = new ArmorHudConfigScreen();
					client.setScreenAndShow(configScreen);
					configScreen.switchTab(2);
				} else if (stepTicks == 6) {
					configScreen.mouseScrolled(configScreen.width / 2.0, configScreen.height / 2.0, 0.0, -20.0);
				} else if (stepTicks == 14) {
					capture(client, "06_config_hands_tab.png", () -> {
						step = 7;
						stepTicks = 0;
					});
				}
			}
			case 7 -> {
				if (stepTicks == 2) {
					configScreen.switchTab(3);
				} else if (stepTicks == 12) {
					capture(client, "07_config_warnings_tab.png", () -> {
						UiTheme.setModernStyle(false);
						UiTheme.setDarkMode(false);
						step = 8;
						stepTicks = 0;
					});
				}
			}
			case 8 -> {
				if (stepTicks == 2) {
					ArmorHudConfig cfg = new ArmorHudConfig();
					cfg.enabled = true;
					cfg.alignment = HudAlignment.VERTICAL;
					cfg.durabilityMode = DurabilityMode.CURRENT_MAX;
					cfg.durabilityTextPosition = DurabilityTextPosition.RIGHT;
					cfg.durabilityWarning = true;
					cfg.warningPosition = WarningPosition.AUTO;
					cfg.setRelativePosition(60, 120, 854, 480);

					List<ItemStack> stacks = List.of(
						ItemStack.EMPTY,
						ItemStack.EMPTY,
						createDamagedItem(Items.DIAMOND_HELMET, 363, 0.85f),
						createDamagedItem(Items.DIAMOND_CHESTPLATE, 528, 0.82f),
						createDamagedItem(Items.DIAMOND_LEGGINGS, 495, 0.12f),
						createDamagedItem(Items.DIAMOND_BOOTS, 429, 0.10f)
					);
					client.setScreenAndShow(new CleanHudTestScreen("Vertical Current/Max + Warning AUTO", cfg, stacks));
				} else if (stepTicks == 10) {
					capture(client, "08_hud_current_max_vertical_custom.png", () -> {
						step = 9;
						stepTicks = 0;
					});
				}
			}
			case 9 -> {
				if (stepTicks == 2) {
					ArmorHudConfig cfg = new ArmorHudConfig();
					cfg.enabled = true;
					cfg.setAlignment(HudAlignment.HORIZONTAL);
					cfg.durabilityMode = DurabilityMode.CURRENT_MAX;
					cfg.durabilityWarning = true;
					cfg.warningPosition = WarningPosition.ABOVE;
					cfg.setRelativePosition(160, 140, 854, 480);

					List<ItemStack> stacks = List.of(
						ItemStack.EMPTY,
						ItemStack.EMPTY,
						createDamagedItem(Items.DIAMOND_HELMET, 363, 0.85f),
						createDamagedItem(Items.DIAMOND_CHESTPLATE, 528, 0.55f),
						createDamagedItem(Items.DIAMOND_LEGGINGS, 495, 0.12f),
						createDamagedItem(Items.DIAMOND_BOOTS, 429, 0.90f)
					);
					client.setScreenAndShow(new CleanHudTestScreen("Horizontal Current/Max BELOW + Warning ABOVE", cfg, stacks));
				} else if (stepTicks == 10) {
					capture(client, "09_hud_current_max_horizontal_custom.png", () -> {
						step = 10;
						stepTicks = 0;
					});
				}
			}
			case 10 -> {
				if (stepTicks == 2) {
					ArmorHudConfig cfg = new ArmorHudConfig();
					cfg.enabled = true;
					cfg.hideWhenFullDurability = true;
					cfg.durabilityMode = DurabilityMode.CURRENT_MAX;
					cfg.setRelativePosition(60, 120, 854, 480);

					List<ItemStack> stacks = List.of(
						ItemStack.EMPTY,
						ItemStack.EMPTY,
						createDamagedItem(Items.DIAMOND_HELMET, 363, 1.0f),
						createDamagedItem(Items.DIAMOND_CHESTPLATE, 528, 0.55f),
						createDamagedItem(Items.DIAMOND_LEGGINGS, 495, 1.0f),
						createDamagedItem(Items.DIAMOND_BOOTS, 429, 0.30f)
					);
					client.setScreenAndShow(new CleanHudTestScreen("Live Hide At Full Durability (Custom)", cfg, stacks, false));
				} else if (stepTicks == 10) {
					capture(client, "10_hud_hide_full_custom.png", () -> {
						step = 11;
						stepTicks = 0;
					});
				}
			}
			case 11 -> {
				if (stepTicks == 2) {
					ArmorHudConfig cfg = new ArmorHudConfig();
					cfg.enabled = true;
					cfg.setVanillaStyle(true);
					cfg.hideWhenFullDurability = true;
					cfg.durabilityMode = DurabilityMode.PERCENTAGE;
					cfg.setRelativePosition(60, 120, 854, 480);

					List<ItemStack> stacks = List.of(
						ItemStack.EMPTY,
						ItemStack.EMPTY,
						createDamagedItem(Items.DIAMOND_HELMET, 363, 1.0f),
						createDamagedItem(Items.DIAMOND_CHESTPLATE, 528, 0.55f),
						createDamagedItem(Items.DIAMOND_LEGGINGS, 495, 1.0f),
						createDamagedItem(Items.DIAMOND_BOOTS, 429, 0.30f)
					);
					client.setScreenAndShow(new CleanHudTestScreen("Live Hide At Full Durability (Vanilla)", cfg, stacks, false));
				} else if (stepTicks == 10) {
					capture(client, "11_hud_hide_full_vanilla.png", () -> {
						step = 12;
						stepTicks = 0;
					});
				}
			}
			case 12 -> {
				if (stepTicks == 2) {
					ArmorHudConfig cfg = new ArmorHudConfig();
					cfg.enabled = true;
					cfg.showOffhandItem = true;
					cfg.showMainHandItem = true;
					cfg.showStackCount = true;
					cfg.durabilityMode = DurabilityMode.CURRENT_MAX;
					cfg.setRelativePosition(60, 140, 854, 480);

					List<ItemStack> stacks = List.of(
						createStack(Items.TOTEM_OF_UNDYING, 1),
						createStack(Items.FIREWORK_ROCKET, 64),
						createDamagedItem(Items.DIAMOND_HELMET, 363, 0.75f),
						createDamagedItem(Items.DIAMOND_CHESTPLATE, 528, 0.65f),
						createDamagedItem(Items.DIAMOND_LEGGINGS, 495, 0.50f),
						createDamagedItem(Items.DIAMOND_BOOTS, 429, 0.40f)
					);
					client.setScreenAndShow(new CleanHudTestScreen("Hand Stack Counts Custom (Totem 1 + Rockets 64)", cfg, stacks));
				} else if (stepTicks == 10) {
					capture(client, "12_hud_hand_counts_custom.png", () -> {
						step = 13;
						stepTicks = 0;
					});
				}
			}
			case 13 -> {
				if (stepTicks == 2) {
					ArmorHudConfig cfg = new ArmorHudConfig();
					cfg.enabled = true;
					cfg.setVanillaStyle(true);
					cfg.showOffhandItem = true;
					cfg.showMainHandItem = true;
					cfg.showStackCount = true;
					cfg.durabilityMode = DurabilityMode.NONE;
					cfg.setRelativePosition(60, 140, 854, 480);

					List<ItemStack> stacks = List.of(
						createStack(Items.TOTEM_OF_UNDYING, 1),
						createStack(Items.ENDER_PEARL, 16),
						createDamagedItem(Items.DIAMOND_HELMET, 363, 0.75f),
						createDamagedItem(Items.DIAMOND_CHESTPLATE, 528, 0.65f),
						createDamagedItem(Items.DIAMOND_LEGGINGS, 495, 0.50f),
						createDamagedItem(Items.DIAMOND_BOOTS, 429, 0.40f)
					);
					client.setScreenAndShow(new CleanHudTestScreen("Hand Stack Counts Vanilla (DurabilityMode.NONE)", cfg, stacks));
				} else if (stepTicks == 10) {
					capture(client, "13_hud_hand_counts_vanilla_none.png", () -> {
						step = 14;
						stepTicks = 0;
					});
				}
			}
			case 14 -> {
				if (stepTicks == 2) {
					ArmorHudConfig cfg = new ArmorHudConfig();
					cfg.enabled = true;
					cfg.durabilityWarning = true;
					cfg.pulseLowDurabilityIcon = true;
					cfg.pulseSpeed = 1.5f;
					cfg.durabilityMode = DurabilityMode.PERCENTAGE;
					cfg.setRelativePosition(60, 120, 854, 480);

					List<ItemStack> stacks = createMockArmorSet(0.08f);
					client.setScreenAndShow(new CleanHudTestScreen("Pulsing Low Durability Warning (Custom)", cfg, stacks));
				} else if (stepTicks == 10) {
					capture(client, "14_hud_pulse_custom.png", () -> {
						step = 15;
						stepTicks = 0;
					});
				}
			}
			case 15 -> {
				if (stepTicks == 2) {
					ArmorHudConfig cfg = new ArmorHudConfig();
					cfg.enabled = true;
					cfg.setVanillaStyle(true);
					cfg.durabilityWarning = true;
					cfg.pulseLowDurabilityIcon = true;
					cfg.pulseSpeed = 1.5f;
					cfg.durabilityMode = DurabilityMode.PERCENTAGE;
					cfg.setRelativePosition(60, 120, 854, 480);

					List<ItemStack> stacks = createMockArmorSet(0.08f);
					client.setScreenAndShow(new CleanHudTestScreen("Pulsing Low Durability Warning (Vanilla)", cfg, stacks));
				} else if (stepTicks == 10) {
					capture(client, "15_hud_pulse_vanilla.png", () -> {
						step = 16;
						stepTicks = 0;
					});
				}
			}
			case 16 -> {
				if (stepTicks == 2) {
					ArmorHudConfig cfg = new ArmorHudConfig();
					cfg.enabled = true;
					cfg.alignment = HudAlignment.VERTICAL;
					cfg.showHelmet = true;
					cfg.showChestplate = false;
					cfg.showLeggings = false;
					cfg.showBoots = true;
					cfg.durabilityMode = DurabilityMode.PERCENTAGE;
					cfg.setRelativePosition(60, 120, 854, 480);

					List<ItemStack> stacks = createMockArmorSet(0.75f);
					client.setScreenAndShow(new CleanHudTestScreen("Helmet + Boots Only Vertical (Custom)", cfg, stacks));
				} else if (stepTicks == 10) {
					capture(client, "16_hud_partial_slots_vertical_custom.png", () -> {
						step = 17;
						stepTicks = 0;
					});
				}
			}
			case 17 -> {
				if (stepTicks == 2) {
					ArmorHudConfig cfg = new ArmorHudConfig();
					cfg.enabled = true;
					cfg.setVanillaStyle(true);
					cfg.setAlignment(HudAlignment.HORIZONTAL);
					cfg.showHelmet = true;
					cfg.showChestplate = false;
					cfg.showLeggings = false;
					cfg.showBoots = true;
					cfg.durabilityMode = DurabilityMode.PERCENTAGE;
					cfg.setRelativePosition(160, 120, 854, 480);

					List<ItemStack> stacks = createMockArmorSet(0.75f);
					client.setScreenAndShow(new CleanHudTestScreen("Helmet + Boots Only Horizontal (Vanilla)", cfg, stacks));
				} else if (stepTicks == 10) {
					capture(client, "17_hud_partial_slots_horizontal_vanilla.png", () -> {
						step = 18;
						stepTicks = 0;
					});
				}
			}
			case 18 -> {
				if (stepTicks == 2) {
					ArmorHudConfig cfg = buildCustomColorTestConfig(false);
					List<ItemStack> stacks = createTieredArmorSet();
					client.setScreenAndShow(new CleanHudTestScreen("Custom Color Thresholds (80/50/30/10 Custom)", cfg, stacks));
				} else if (stepTicks == 10) {
					capture(client, "18_hud_custom_colors_custom.png", () -> {
						step = 19;
						stepTicks = 0;
					});
				}
			}
			case 19 -> {
				if (stepTicks == 2) {
					ArmorHudConfig cfg = buildCustomColorTestConfig(true);
					List<ItemStack> stacks = createTieredArmorSet();
					client.setScreenAndShow(new CleanHudTestScreen("Custom Color Thresholds (80/50/30/10 Vanilla)", cfg, stacks));
				} else if (stepTicks == 10) {
					capture(client, "19_hud_custom_colors_vanilla.png", () -> {
						step = 20;
						stepTicks = 0;
					});
				}
			}
			case 20 -> {
				if (stepTicks == 2) {
					layoutConfig = new ArmorHudConfig();
					layoutConfig.setRelativePosition(40, 80, 854, 480);
					layoutScreen = ArmorHudConfigScreen.createHudLayoutScreen(null, layoutConfig, () -> {});
					client.setScreenAndShow(layoutScreen);
				} else if (stepTicks == 10) {
					HudElement el = layoutScreen.getSelectedElement();
					int sw = layoutScreen.width;
					int sh = layoutScreen.height;
					HudRect before = el.resolveBounds(sw, sh);
					double sx = before.centerX();
					double sy = before.centerY();
					double dx = (sw / 2.0) - sx;
					double dy = (sh / 2.0) - sy;
					layoutScreen.mouseClicked(new MouseButtonEvent(sx, sy, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0)), false);
					layoutScreen.mouseDragged(new MouseButtonEvent(sw / 2.0, sh / 2.0, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0)), dx, dy);
					HudRect atCenter = el.resolveBounds(sw, sh);
					check("HUD_LAYOUT_CENTER_SNAP", Math.abs(atCenter.centerX() - sw / 2) <= 2 && Math.abs(atCenter.centerY() - sh / 2) <= 2,
						"center=(" + atCenter.centerX() + "," + atCenter.centerY() + ") screenCenter=(" + (sw / 2) + "," + (sh / 2) + ")");
				} else if (stepTicks == 14) {
					capture(client, "20_hud_layout_center_snap.png", () -> {
						layoutScreen.mouseReleased(new MouseButtonEvent(layoutScreen.width / 2.0, layoutScreen.height / 2.0, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0)));
						step = 21;
						stepTicks = 0;
					});
				}
			}
			case 21 -> {
				if (stepTicks == 2) {
					int sw = layoutScreen.width;
					int sh = layoutScreen.height;
					HudElement el = layoutScreen.getSelectedElement();
					layoutScreen.setGridSnapOverrideForTest(true);
					HudRect cur = el.resolveBounds(sw, sh);
					double sx = cur.centerX();
					double sy = cur.centerY();
					double tx = sx - 125;
					double ty = sy - 57;
					layoutScreen.mouseClicked(new MouseButtonEvent(sx, sy, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0)), false);
					layoutScreen.mouseDragged(new MouseButtonEvent(tx, ty, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0)), -125, -57);
					layoutScreen.mouseReleased(new MouseButtonEvent(tx, ty, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0)));

					HudRect snapped = el.resolveBounds(sw, sh);
					check("HUD_LAYOUT_GRID_SNAP", snapped.x() % 8 == 0 && snapped.y() % 8 == 0,
						"snapped=(" + snapped.x() + "," + snapped.y() + ")");

					int preNudgeX = snapped.x();
					layoutScreen.nudgeSelected(1, 0);
					HudRect nudged = el.resolveBounds(sw, sh);
					check("HUD_LAYOUT_ARROW_NUDGE", nudged.x() == preNudgeX + 1,
						"preNudgeX=" + preNudgeX + " afterNudgeX=" + nudged.x());

					HudRect box = el.resolveBounds(sw, sh).padded(HudLayoutScreen.BOX_PAD);
					double hx = box.right();
					double hy = box.bottom();
					layoutScreen.mouseClicked(new MouseButtonEvent(hx, hy, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0)), false);
					layoutScreen.mouseDragged(new MouseButtonEvent(hx + 36, hy + 36, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0)), 36, 36);
					layoutScreen.mouseReleased(new MouseButtonEvent(hx + 36, hy + 36, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0)));
					check("HUD_LAYOUT_RESIZE", layoutConfig.scale > 1.15f, "scale=" + layoutConfig.scale);
				} else if (stepTicks == 12) {
					capture(client, "21_hud_layout_grid_nudge_resize.png", () -> {
						layoutScreen.setGridSnapOverrideForTest(false);
						step = 22;
						stepTicks = 0;
					});
				}
			}
			case 22 -> {
				if (stepTicks == 2) {
					int sw = layoutScreen.width;
					int sh = layoutScreen.height;
					HudElement el = layoutScreen.getSelectedElement();
					HudRect cur = el.resolveBounds(sw, sh);
					double sx = cur.centerX();
					double sy = cur.centerY();
					layoutScreen.mouseClicked(new MouseButtonEvent(sx, sy, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0)), false);
					layoutScreen.mouseDragged(new MouseButtonEvent(-500, -500, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0)), -500 - sx, -500 - sy);
					layoutScreen.mouseReleased(new MouseButtonEvent(-500, -500, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0)));

					HudRect tucked = el.resolveBounds(sw, sh);
					check("HUD_LAYOUT_OFFEDGE_TUCK",
						tucked.right() == ArmorHudRenderer.MIN_VISIBLE_PX && tucked.bottom() == ArmorHudRenderer.MIN_VISIBLE_PX,
						"tuckedRect=" + tucked + " expectedRightBottom=" + ArmorHudRenderer.MIN_VISIBLE_PX);
				} else if (stepTicks == 12) {
					capture(client, "22_hud_layout_offedge_tuck.png", () -> {
						layoutScreen.saveAndClose();
						step = 23;
						stepTicks = 0;
					});
				}
			}
			case 23 -> {
				if (failures > 0) {
					LOGGER.error("[AUTOTEST] Completed with {} failure(s)!", failures);
				} else {
					LOGGER.info("[AUTOTEST] All Clean HUD 26.3-exp test assertions and screenshot stages PASSED!");
				}
				running = false;
				client.stop();
			}
		}
	}

	private static ArmorHudConfig buildCustomColorTestConfig(boolean vanillaStyle) {
		ArmorHudConfig cfg = new ArmorHudConfig();
		cfg.enabled = true;
		cfg.setVanillaStyle(vanillaStyle);
		cfg.alignment = HudAlignment.VERTICAL;
		cfg.durabilityMode = DurabilityMode.PERCENTAGE;
		cfg.showDurabilityBar = true;
		cfg.matchTextColorToBar = true;
		cfg.customDurabilityColors = true;
		cfg.thresholdHigh = 60;
		cfg.thresholdMedium = 40;
		cfg.thresholdLow = 20;
		cfg.colorHigh = 0xFF00E5FF;
		cfg.colorMedium = 0xFFFF00FF;
		cfg.colorLow = 0xFFFFFF00;
		cfg.colorCritical = 0xFFAA00FF;
		cfg.setRelativePosition(60, 120, 854, 480);
		return cfg;
	}

	private static List<ItemStack> createTieredArmorSet() {
		List<ItemStack> stacks = new ArrayList<>(6);
		stacks.add(ItemStack.EMPTY);
		stacks.add(ItemStack.EMPTY);
		stacks.add(createDamagedItem(Items.DIAMOND_HELMET, 363, 0.80f));
		stacks.add(createDamagedItem(Items.DIAMOND_CHESTPLATE, 528, 0.50f));
		stacks.add(createDamagedItem(Items.DIAMOND_LEGGINGS, 495, 0.30f));
		stacks.add(createDamagedItem(Items.DIAMOND_BOOTS, 429, 0.10f));
		return stacks;
	}

	private static List<ItemStack> createMockArmorSet(float healthFraction) {
		List<ItemStack> stacks = new ArrayList<>(6);
		stacks.add(createDamagedItem(Items.SHIELD, 336, healthFraction));
		stacks.add(createDamagedItem(Items.NETHERITE_SWORD, 2031, healthFraction));
		stacks.add(createDamagedItem(Items.DIAMOND_HELMET, 363, healthFraction));
		stacks.add(createDamagedItem(Items.NETHERITE_CHESTPLATE, 592, healthFraction));
		stacks.add(createDamagedItem(Items.DIAMOND_LEGGINGS, 495, healthFraction));
		stacks.add(createDamagedItem(Items.DIAMOND_BOOTS, 429, healthFraction));
		return stacks;
	}

	private static ItemStack createDamagedItem(Item item, int maxDamage, float healthFraction) {
		Holder<Item> holder = Holder.direct(item, DataComponentMap.EMPTY);
		ItemStack stack = new ItemStack(holder);
		stack.set(DataComponents.MAX_DAMAGE, maxDamage);
		int damage = healthFraction >= 1.0f
			? 0
			: Math.max(0, Math.min(maxDamage - 1, (int) (maxDamage * (1.0f - healthFraction))));
		stack.set(DataComponents.DAMAGE, damage);
		stack.set(DataComponents.ITEM_MODEL, BuiltInRegistries.ITEM.getKey(item));
		return stack;
	}

	private static ItemStack createStack(Item item, int count) {
		Holder<Item> holder = Holder.direct(item, DataComponentMap.EMPTY);
		ItemStack stack = new ItemStack(holder);
		stack.set(DataComponents.MAX_STACK_SIZE, Math.max(1, count));
		stack.set(DataComponents.ITEM_MODEL, BuiltInRegistries.ITEM.getKey(item));
		stack.setCount(count);
		return stack;
	}

	private static void capture(Minecraft mc, String filename, Runnable onDone) {
		capturing = true;
		Path dir = Path.of("screenshots");
		try {
			Files.createDirectories(dir);
		} catch (Exception ignored) {
		}
		Path targetFile = dir.resolve(filename);

		Screenshot.takeScreenshot(mc.gameRenderer.mainRenderTarget(), nativeImage -> {
			try {
				nativeImage.writeToFile(targetFile);
				LOGGER.info("[AUTOTEST] Saved: {}", targetFile.toAbsolutePath());
			} catch (Exception e) {
				failures++;
				LOGGER.error("[AUTOTEST] Failed saving: {}", filename, e);
			} finally {
				nativeImage.close();
				mc.execute(() -> {
					capturing = false;
					if (onDone != null) {
						onDone.run();
					}
				});
			}
		});
	}
}
