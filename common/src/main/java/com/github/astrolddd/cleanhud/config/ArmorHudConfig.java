package com.github.astrolddd.cleanhud.config;

import java.util.Arrays;

public class ArmorHudConfig {
	public static final int SPLIT_SLOT_COUNT = 6;

	public boolean enabled = true;
	public float posX = 0.02f;
	public float posY = 0.55f;
	public boolean useRelativePosition = true;
	public float scale = 1.0f;
	public float rotation = 0.0f;
	public DurabilityMode durabilityMode = DurabilityMode.PERCENTAGE;
	public DurabilityTextPosition durabilityTextPosition = DurabilityTextPosition.RIGHT;
	public float durabilityTextScale = 1.0f;
	public boolean matchTextColorToBar = false;
	public boolean showDurabilityBar = true;
	public boolean showOffhandItem = true;
	public boolean showMainHandItem = true;
	public boolean mainHandToolsOnly = false;
	public MainHandPosition mainHandPosition = MainHandPosition.ABOVE;
	public MainHandPosition offhandPosition = MainHandPosition.ABOVE;
	public boolean reverseArmorOrder = false;
	public boolean showBackground = false;
	public float backgroundOpacity = 0.35f;
	public boolean vanillaStyle = false;
	public boolean showOutline = false;
	public boolean playBreakSound = true;
	public int breakSoundCount = 1;
	public float breakSoundInterval = 1.0f;

	public boolean isVanillaStyle() {
		return vanillaStyle || showOutline;
	}

	public void setVanillaStyle(boolean val) {
		this.vanillaStyle = val;
		this.showOutline = val;
	}
	public int spacing = 1;
	public int padding = 0;
	public HudAlignment alignment = HudAlignment.VERTICAL;
	public HotbarSplitMode hotbarSplitMode = HotbarSplitMode.ARMOR_2_AND_2;
	public int hotbarSplitGap = 4;
	public int[] splitSlotOffsetX = new int[SPLIT_SLOT_COUNT];
	public int[] splitSlotOffsetY = new int[SPLIT_SLOT_COUNT];
	public boolean hideVanillaArmorBar = false;
	public boolean hideInSpectator = false;
	public boolean durabilityWarning = false;
	public int durabilityWarningThreshold = 20;
	public WarningPosition warningPosition = WarningPosition.AUTO;
	public GuiTheme guiTheme = GuiTheme.DEFAULT;
	public boolean darkTheme = false;
	public float guiScale = 1.0f;
	public float guiOpacity = 0.80f;

	public boolean hideWhenFullDurability = false;
	public boolean hideDurabilityBarAtFull = false;
	public boolean showStackCount = true;
	public boolean countMatchingInventoryItems = false;
	public boolean showBowArrowCount = true;
	public boolean showBowAmmoIcon = true;
	public boolean showTotemCount = true;
	public boolean pulseLowDurabilityIcon = false;
	public float pulseSpeed = 1.0f;
	public boolean showHelmet = true;
	public boolean showChestplate = true;
	public boolean showLeggings = true;
	public boolean showBoots = true;
	public boolean customDurabilityColors = false;
	public int thresholdHigh = 60;
	public int thresholdMedium = 40;
	public int thresholdLow = 20;
	public int colorHigh = 0xFF35FF5A;
	public int colorMedium = 0xFFFFE24A;
	public int colorLow = 0xFFFFA033;
	public int colorCritical = 0xFFFF3B3B;

	public int savedVerticalSpacing = 1;
	public DurabilityTextPosition savedVerticalTextPosition = DurabilityTextPosition.RIGHT;
	public float savedVerticalTextScale = 1.0f;

	public void setAlignment(HudAlignment newAlignment) {
		if (this.alignment == newAlignment) {
			return;
		}
		if (newAlignment == HudAlignment.HORIZONTAL) {
			if (this.alignment == HudAlignment.VERTICAL) {
				this.savedVerticalSpacing = this.spacing;
				this.savedVerticalTextPosition = this.durabilityTextPosition;
				this.savedVerticalTextScale = this.durabilityTextScale;
			}
			this.alignment = HudAlignment.HORIZONTAL;
			this.spacing = 5;
			this.durabilityTextPosition = DurabilityTextPosition.BELOW;
			this.durabilityTextScale = 0.75f;
		} else if (newAlignment == HudAlignment.HOTBAR_SPLIT) {
			if (this.alignment == HudAlignment.VERTICAL) {
				this.savedVerticalSpacing = this.spacing;
				this.savedVerticalTextPosition = this.durabilityTextPosition;
				this.savedVerticalTextScale = this.durabilityTextScale;
			}
			this.alignment = HudAlignment.HOTBAR_SPLIT;
		} else {
			this.alignment = HudAlignment.VERTICAL;
			this.spacing = this.savedVerticalSpacing;
			this.durabilityTextPosition = this.savedVerticalTextPosition != null ? this.savedVerticalTextPosition : DurabilityTextPosition.RIGHT;
			this.durabilityTextScale = clamp(this.savedVerticalTextScale, 0.5f, 1.5f);
		}
	}

	public int getSplitSlotOffsetX(int slotIndex) {
		ensureSplitOffsets();
		return (slotIndex >= 0 && slotIndex < SPLIT_SLOT_COUNT) ? splitSlotOffsetX[slotIndex] : 0;
	}

	public int getSplitSlotOffsetY(int slotIndex) {
		ensureSplitOffsets();
		return (slotIndex >= 0 && slotIndex < SPLIT_SLOT_COUNT) ? splitSlotOffsetY[slotIndex] : 0;
	}

	public void setSplitSlotOffsetX(int slotIndex, int offsetX) {
		ensureSplitOffsets();
		if (slotIndex >= 0 && slotIndex < SPLIT_SLOT_COUNT) {
			splitSlotOffsetX[slotIndex] = clamp(offsetX, -2000, 2000);
		}
	}

	public void setSplitSlotOffsetY(int slotIndex, int offsetY) {
		ensureSplitOffsets();
		if (slotIndex >= 0 && slotIndex < SPLIT_SLOT_COUNT) {
			splitSlotOffsetY[slotIndex] = clamp(offsetY, -2000, 2000);
		}
	}

	public void resetSplitSlotOffset(int slotIndex) {
		ensureSplitOffsets();
		if (slotIndex >= 0 && slotIndex < SPLIT_SLOT_COUNT) {
			splitSlotOffsetX[slotIndex] = 0;
			splitSlotOffsetY[slotIndex] = 0;
		}
	}

	public void resetAllSplitSlotOffsets() {
		splitSlotOffsetX = new int[SPLIT_SLOT_COUNT];
		splitSlotOffsetY = new int[SPLIT_SLOT_COUNT];
	}

	private void ensureSplitOffsets() {
		if (splitSlotOffsetX == null || splitSlotOffsetX.length != SPLIT_SLOT_COUNT) {
			int[] next = new int[SPLIT_SLOT_COUNT];
			if (splitSlotOffsetX != null) {
				System.arraycopy(splitSlotOffsetX, 0, next, 0, Math.min(splitSlotOffsetX.length, SPLIT_SLOT_COUNT));
			}
			splitSlotOffsetX = next;
		}
		if (splitSlotOffsetY == null || splitSlotOffsetY.length != SPLIT_SLOT_COUNT) {
			int[] next = new int[SPLIT_SLOT_COUNT];
			if (splitSlotOffsetY != null) {
				System.arraycopy(splitSlotOffsetY, 0, next, 0, Math.min(splitSlotOffsetY.length, SPLIT_SLOT_COUNT));
			}
			splitSlotOffsetY = next;
		}
	}

	public ArmorHudConfig copy() {
		ArmorHudConfig copy = new ArmorHudConfig();
		copy.enabled = enabled;
		copy.posX = posX;
		copy.posY = posY;
		copy.useRelativePosition = useRelativePosition;
		copy.scale = scale;
		copy.rotation = rotation;
		copy.durabilityMode = durabilityMode;
		copy.durabilityTextPosition = durabilityTextPosition;
		copy.durabilityTextScale = durabilityTextScale;
		copy.matchTextColorToBar = matchTextColorToBar;
		copy.showDurabilityBar = showDurabilityBar;
		copy.showOffhandItem = showOffhandItem;
		copy.showMainHandItem = showMainHandItem;
		copy.mainHandToolsOnly = mainHandToolsOnly;
		copy.mainHandPosition = mainHandPosition;
		copy.offhandPosition = offhandPosition;
		copy.reverseArmorOrder = reverseArmorOrder;
		copy.showBackground = showBackground;
		copy.backgroundOpacity = backgroundOpacity;
		copy.vanillaStyle = isVanillaStyle();
		copy.showOutline = copy.vanillaStyle;
		copy.playBreakSound = playBreakSound;
		copy.breakSoundCount = breakSoundCount;
		copy.breakSoundInterval = breakSoundInterval;
		copy.spacing = spacing;
		copy.padding = padding;
		copy.alignment = alignment;
		copy.hotbarSplitMode = hotbarSplitMode;
		copy.hotbarSplitGap = hotbarSplitGap;
		ensureSplitOffsets();
		copy.splitSlotOffsetX = Arrays.copyOf(splitSlotOffsetX, SPLIT_SLOT_COUNT);
		copy.splitSlotOffsetY = Arrays.copyOf(splitSlotOffsetY, SPLIT_SLOT_COUNT);
		copy.hideVanillaArmorBar = hideVanillaArmorBar;
		copy.hideInSpectator = hideInSpectator;
		copy.durabilityWarning = durabilityWarning;
		copy.durabilityWarningThreshold = durabilityWarningThreshold;
		copy.warningPosition = warningPosition;
		copy.guiTheme = guiTheme;
		copy.darkTheme = darkTheme;
		copy.guiScale = guiScale;
		copy.guiOpacity = guiOpacity;
		copy.hideWhenFullDurability = hideWhenFullDurability;
		copy.hideDurabilityBarAtFull = hideDurabilityBarAtFull;
		copy.showStackCount = showStackCount;
		copy.countMatchingInventoryItems = countMatchingInventoryItems;
		copy.showBowArrowCount = showBowArrowCount;
		copy.showBowAmmoIcon = showBowAmmoIcon;
		copy.showTotemCount = showTotemCount;
		copy.pulseLowDurabilityIcon = pulseLowDurabilityIcon;
		copy.pulseSpeed = pulseSpeed;
		copy.showHelmet = showHelmet;
		copy.showChestplate = showChestplate;
		copy.showLeggings = showLeggings;
		copy.showBoots = showBoots;
		copy.customDurabilityColors = customDurabilityColors;
		copy.thresholdHigh = thresholdHigh;
		copy.thresholdMedium = thresholdMedium;
		copy.thresholdLow = thresholdLow;
		copy.colorHigh = colorHigh;
		copy.colorMedium = colorMedium;
		copy.colorLow = colorLow;
		copy.colorCritical = colorCritical;
		copy.savedVerticalSpacing = savedVerticalSpacing;
		copy.savedVerticalTextPosition = savedVerticalTextPosition;
		copy.savedVerticalTextScale = savedVerticalTextScale;
		return copy;
	}

	public int resolveX(int screenWidth) {
		if (useRelativePosition) {
			return Math.round(posX * screenWidth);
		}
		return Math.round(posX);
	}

	public int resolveY(int screenHeight) {
		if (useRelativePosition) {
			return Math.round(posY * screenHeight);
		}
		return Math.round(posY);
	}

	public void setRelativePosition(int x, int y, int screenWidth, int screenHeight) {
		useRelativePosition = true;
		posX = screenWidth > 0 ? (float) x / screenWidth : 0;
		posY = screenHeight > 0 ? (float) y / screenHeight : 0;
	}

	public void validate() {
		scale = clamp(scale, 0.5f, 2.5f);
		rotation = rotation % 360.0f;
		if (rotation < 0.0f) {
			rotation += 360.0f;
		}
		spacing = clamp(spacing, 0, 12);
		padding = clamp(padding, 0, 8);
		backgroundOpacity = clamp(backgroundOpacity, 0.0f, 1.0f);
		durabilityWarningThreshold = clamp(durabilityWarningThreshold, 1, 100);
		if (warningPosition == null) {
			warningPosition = WarningPosition.AUTO;
		}
		breakSoundCount = clamp(breakSoundCount, 1, 99);
		breakSoundInterval = clamp(breakSoundInterval, 0.1f, 10.0f);
		if (durabilityMode == null) {
			durabilityMode = DurabilityMode.PERCENTAGE;
		}
		if (durabilityTextPosition == null) {
			durabilityTextPosition = DurabilityTextPosition.RIGHT;
		}
		durabilityTextScale = clamp(durabilityTextScale, 0.5f, 1.5f);
		if (alignment == null) {
			alignment = HudAlignment.VERTICAL;
		}
		if (hotbarSplitMode == null) {
			hotbarSplitMode = HotbarSplitMode.ARMOR_2_AND_2;
		}
		hotbarSplitGap = clamp(hotbarSplitGap, 0, 24);
		ensureSplitOffsets();
		for (int i = 0; i < SPLIT_SLOT_COUNT; i++) {
			splitSlotOffsetX[i] = clamp(splitSlotOffsetX[i], -2000, 2000);
			splitSlotOffsetY[i] = clamp(splitSlotOffsetY[i], -2000, 2000);
		}
		savedVerticalSpacing = clamp(savedVerticalSpacing, 0, 12);
		if (savedVerticalTextPosition == null) {
			savedVerticalTextPosition = DurabilityTextPosition.RIGHT;
		}
		savedVerticalTextScale = clamp(savedVerticalTextScale, 0.5f, 1.5f);
		if (mainHandPosition == null) {
			mainHandPosition = MainHandPosition.ABOVE;
		}
		if (offhandPosition == null) {
			offhandPosition = MainHandPosition.ABOVE;
		}
		if (guiTheme == null) {
			guiTheme = GuiTheme.DEFAULT;
		}
		guiScale = clamp(guiScale, 0.70f, 1.30f);
		guiOpacity = clamp(guiOpacity, 0.20f, 1.00f);
		if (!Float.isFinite(pulseSpeed)) pulseSpeed = 1.0f;
		pulseSpeed = clamp(pulseSpeed, 0.5f, 3.0f);
		thresholdLow = clamp(thresholdLow, 1, 97);
		thresholdMedium = clamp(thresholdMedium, thresholdLow + 1, 98);
		thresholdHigh = clamp(thresholdHigh, thresholdMedium + 1, 99);
		colorHigh = normalizeOpaqueColor(colorHigh, 0xFF35FF5A);
		colorMedium = normalizeOpaqueColor(colorMedium, 0xFFFFE24A);
		colorLow = normalizeOpaqueColor(colorLow, 0xFFFFA033);
		colorCritical = normalizeOpaqueColor(colorCritical, 0xFFFF3B3B);
		if (useRelativePosition) {
			if (!Float.isFinite(posX)) posX = 0.02f;
			if (!Float.isFinite(posY)) posY = 0.55f;
			posX = clamp(posX, -1.0f, 2.0f);
			posY = clamp(posY, -1.0f, 2.0f);
		}
		if (showOutline && !vanillaStyle) {
			vanillaStyle = true;
		}
		showOutline = isVanillaStyle();
		vanillaStyle = showOutline;
	}

	private static int normalizeOpaqueColor(int color, int fallback) {
		return color == 0 ? fallback : (color | 0xFF000000);
	}

	private static int clamp(int value, int min, int max) {
		return Math.max(min, Math.min(max, value));
	}

	private static float clamp(float value, float min, float max) {
		return Math.max(min, Math.min(max, value));
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj) return true;
		if (obj == null || getClass() != obj.getClass()) return false;
		ArmorHudConfig other = (ArmorHudConfig) obj;
		return enabled == other.enabled &&
			Float.compare(other.posX, posX) == 0 &&
			Float.compare(other.posY, posY) == 0 &&
			useRelativePosition == other.useRelativePosition &&
			Float.compare(other.scale, scale) == 0 &&
			Float.compare(other.rotation, rotation) == 0 &&
			durabilityMode == other.durabilityMode &&
			durabilityTextPosition == other.durabilityTextPosition &&
			Float.compare(other.durabilityTextScale, durabilityTextScale) == 0 &&
			matchTextColorToBar == other.matchTextColorToBar &&
			showDurabilityBar == other.showDurabilityBar &&
			showOffhandItem == other.showOffhandItem &&
			showMainHandItem == other.showMainHandItem &&
			mainHandToolsOnly == other.mainHandToolsOnly &&
			mainHandPosition == other.mainHandPosition &&
			offhandPosition == other.offhandPosition &&
			reverseArmorOrder == other.reverseArmorOrder &&
			showBackground == other.showBackground &&
			Float.compare(other.backgroundOpacity, backgroundOpacity) == 0 &&
			isVanillaStyle() == other.isVanillaStyle() &&
			playBreakSound == other.playBreakSound &&
			breakSoundCount == other.breakSoundCount &&
			Float.compare(other.breakSoundInterval, breakSoundInterval) == 0 &&
			spacing == other.spacing &&
			padding == other.padding &&
			alignment == other.alignment &&
			hotbarSplitMode == other.hotbarSplitMode &&
			hotbarSplitGap == other.hotbarSplitGap &&
			Arrays.equals(normalizedOffsets(splitSlotOffsetX), normalizedOffsets(other.splitSlotOffsetX)) &&
			Arrays.equals(normalizedOffsets(splitSlotOffsetY), normalizedOffsets(other.splitSlotOffsetY)) &&
			hideVanillaArmorBar == other.hideVanillaArmorBar &&
			hideInSpectator == other.hideInSpectator &&
			durabilityWarning == other.durabilityWarning &&
			durabilityWarningThreshold == other.durabilityWarningThreshold &&
			warningPosition == other.warningPosition &&
			guiTheme == other.guiTheme &&
			darkTheme == other.darkTheme &&
			Float.compare(other.guiScale, guiScale) == 0 &&
			Float.compare(other.guiOpacity, guiOpacity) == 0 &&
			hideWhenFullDurability == other.hideWhenFullDurability &&
			hideDurabilityBarAtFull == other.hideDurabilityBarAtFull &&
			showStackCount == other.showStackCount &&
			countMatchingInventoryItems == other.countMatchingInventoryItems &&
			showBowArrowCount == other.showBowArrowCount &&
			showBowAmmoIcon == other.showBowAmmoIcon &&
			showTotemCount == other.showTotemCount &&
			pulseLowDurabilityIcon == other.pulseLowDurabilityIcon &&
			Float.compare(other.pulseSpeed, pulseSpeed) == 0 &&
			showHelmet == other.showHelmet &&
			showChestplate == other.showChestplate &&
			showLeggings == other.showLeggings &&
			showBoots == other.showBoots &&
			customDurabilityColors == other.customDurabilityColors &&
			thresholdHigh == other.thresholdHigh &&
			thresholdMedium == other.thresholdMedium &&
			thresholdLow == other.thresholdLow &&
			colorHigh == other.colorHigh &&
			colorMedium == other.colorMedium &&
			colorLow == other.colorLow &&
			colorCritical == other.colorCritical;
	}

	private static int[] normalizedOffsets(int[] arr) {
		if (arr == null || arr.length != SPLIT_SLOT_COUNT) {
			int[] out = new int[SPLIT_SLOT_COUNT];
			if (arr != null) {
				System.arraycopy(arr, 0, out, 0, Math.min(arr.length, SPLIT_SLOT_COUNT));
			}
			return out;
		}
		return arr;
	}

	public void apply(ArmorHudConfig other) {
		if (other == null) return;
		this.enabled = other.enabled;
		this.posX = other.posX;
		this.posY = other.posY;
		this.useRelativePosition = other.useRelativePosition;
		this.scale = other.scale;
		this.rotation = other.rotation;
		this.durabilityMode = other.durabilityMode;
		this.durabilityTextPosition = other.durabilityTextPosition;
		this.durabilityTextScale = other.durabilityTextScale;
		this.matchTextColorToBar = other.matchTextColorToBar;
		this.showDurabilityBar = other.showDurabilityBar;
		this.showOffhandItem = other.showOffhandItem;
		this.showMainHandItem = other.showMainHandItem;
		this.mainHandToolsOnly = other.mainHandToolsOnly;
		this.mainHandPosition = other.mainHandPosition;
		this.offhandPosition = other.offhandPosition;
		this.reverseArmorOrder = other.reverseArmorOrder;
		this.showBackground = other.showBackground;
		this.backgroundOpacity = other.backgroundOpacity;
		this.setVanillaStyle(other.isVanillaStyle());
		this.playBreakSound = other.playBreakSound;
		this.breakSoundCount = other.breakSoundCount;
		this.breakSoundInterval = other.breakSoundInterval;
		this.spacing = other.spacing;
		this.padding = other.padding;
		this.alignment = other.alignment;
		this.hotbarSplitMode = other.hotbarSplitMode;
		this.hotbarSplitGap = other.hotbarSplitGap;
		this.splitSlotOffsetX = Arrays.copyOf(normalizedOffsets(other.splitSlotOffsetX), SPLIT_SLOT_COUNT);
		this.splitSlotOffsetY = Arrays.copyOf(normalizedOffsets(other.splitSlotOffsetY), SPLIT_SLOT_COUNT);
		this.hideVanillaArmorBar = other.hideVanillaArmorBar;
		this.hideInSpectator = other.hideInSpectator;
		this.durabilityWarning = other.durabilityWarning;
		this.durabilityWarningThreshold = other.durabilityWarningThreshold;
		this.warningPosition = other.warningPosition;
		this.guiTheme = other.guiTheme;
		this.darkTheme = other.darkTheme;
		this.guiScale = other.guiScale;
		this.guiOpacity = other.guiOpacity;
		this.hideWhenFullDurability = other.hideWhenFullDurability;
		this.hideDurabilityBarAtFull = other.hideDurabilityBarAtFull;
		this.showStackCount = other.showStackCount;
		this.countMatchingInventoryItems = other.countMatchingInventoryItems;
		this.showBowArrowCount = other.showBowArrowCount;
		this.showBowAmmoIcon = other.showBowAmmoIcon;
		this.showTotemCount = other.showTotemCount;
		this.pulseLowDurabilityIcon = other.pulseLowDurabilityIcon;
		this.pulseSpeed = other.pulseSpeed;
		this.showHelmet = other.showHelmet;
		this.showChestplate = other.showChestplate;
		this.showLeggings = other.showLeggings;
		this.showBoots = other.showBoots;
		this.customDurabilityColors = other.customDurabilityColors;
		this.thresholdHigh = other.thresholdHigh;
		this.thresholdMedium = other.thresholdMedium;
		this.thresholdLow = other.thresholdLow;
		this.colorHigh = other.colorHigh;
		this.colorMedium = other.colorMedium;
		this.colorLow = other.colorLow;
		this.colorCritical = other.colorCritical;
		this.savedVerticalSpacing = other.savedVerticalSpacing;
		this.savedVerticalTextPosition = other.savedVerticalTextPosition;
		this.savedVerticalTextScale = other.savedVerticalTextScale;
	}
}
