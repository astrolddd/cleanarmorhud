package com.github.astrolddd.cleanhud.screen;

import com.astrolddd.vanadium.hud.HudElement;
import com.astrolddd.vanadium.hud.HudLayoutScreen;
import com.astrolddd.vanadium.hud.HudRect;
import com.astrolddd.vanadium.screen.BaseConfigScreen;
import com.astrolddd.vanadium.screen.ConfigEntry;
import com.astrolddd.vanadium.screen.ConfigSection;
import com.astrolddd.vanadium.screen.ConfigTab;
import com.astrolddd.vanadium.theme.UiTheme;
import com.astrolddd.vanadium.util.InputCompat;
import com.astrolddd.vanadium.widget.ColorButton;
import com.astrolddd.vanadium.widget.ColorPickerDialog;
import com.astrolddd.vanadium.widget.DropdownWidget.DropdownItem;
import com.astrolddd.vanadium.widget.SmoothSlider;
import com.astrolddd.vanadium.widget.Widget;
import com.github.astrolddd.cleanhud.CleanHudClient;
import com.github.astrolddd.cleanhud.config.*;
import com.github.astrolddd.cleanhud.hud.ArmorHudRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

public class ArmorHudConfigScreen extends BaseConfigScreen {
    private final ArmorHudConfig config;
    private ArmorHudConfig workingCopy;
    private ColorPickerDialog colorPickerDialog;

    public ArmorHudConfigScreen() {
        this(null);
    }

    public ArmorHudConfigScreen(Screen parent) {
        super(Component.translatable("screen.cleanhud.config"), parent, "cleanhud", "cleanarmorhud", "CleanArmorHUD");
        this.config = ConfigManager.get();
        this.workingCopy = config.copy();
        UiTheme.setDarkMode(workingCopy.darkTheme);
        UiTheme.initClassicTransparency(workingCopy.guiOpacity);
        if (getThemeConfig() != null) {
            getThemeConfig().setTransparency(UiTheme.getTransparency());
        }
        this.guiScaleMultiplier = workingCopy.guiScale;
    }

    public boolean isColorPickerActive() {
        return colorPickerDialog != null && colorPickerDialog.isActive();
    }

    private void openColorPicker(String title, int initialColor, ColorButton targetButton, IntConsumer onApplied) {
        clearFocusedWidget();
        colorPickerDialog = new ColorPickerDialog(title, false);
        colorPickerDialog.x = (this.width - colorPickerDialog.width) / 2;
        colorPickerDialog.y = (this.height - colorPickerDialog.height) / 2;
        colorPickerDialog.open(initialColor | 0xFF000000, argb -> {
            int opaque = argb | 0xFF000000;
            onApplied.accept(opaque);
            if (targetButton != null) {
                targetButton.setColor(opaque);
            }
            onSettingChanged();
        }, null);
    }

    public void openColorPickerForTest(String title, int initialColor, IntConsumer onApplied) {
        openColorPicker(title, initialColor, null, onApplied);
    }

    public ColorPickerDialog getColorPickerDialogForTest() {
        return colorPickerDialog;
    }

    public int scrollWidgetIntoViewForTest(Widget target) {
        if (scrollContainer == null || target == null) return 0;
        int viewportY = getScrollViewportY();
        int viewportH = getScrollViewportH();
        int relTop = target.y - viewportY;
        int relBottom = relTop + target.height;
        float cur = scrollContainer.getScrollY();
        if (relTop < cur + 4) {
            scrollContainer.setScrollY(Math.max(0.0f, relTop - 8.0f));
        } else if (relBottom > cur + viewportH - 4) {
            scrollContainer.setScrollY(Math.min((float) scrollContainer.getMaxScroll(), relBottom - viewportH + 8.0f));
        }
        return Math.round(scrollContainer.getScrollY());
    }

    @Override
    protected void buildConfig() {
        ConfigTab layoutTab = addTab("Layout");

        ConfigSection displaySec = layoutTab.addSection("HUD Display & Alignment", "Visibility, scale, rotation, and spacing");
        displaySec.addToggle("Enable Armor HUD", workingCopy.enabled, v -> {
            workingCopy.enabled = v;
            onSettingChanged();
        });

        displaySec.addKeybind("Keybind", CleanHudClient.OPEN_CONFIG_KEY);

        var alignmentItems = List.of(
            new DropdownItem<>(HudAlignment.VERTICAL, "Vertical", null),
            new DropdownItem<>(HudAlignment.HORIZONTAL, "Horizontal", null),
            new DropdownItem<>(HudAlignment.HOTBAR_SPLIT, "Hotbar Split", null)
        );
        displaySec.addDropdown("Orientation", alignmentItems, workingCopy.alignment, a -> {
            workingCopy.setAlignment(a);
            onSettingChanged();
            setCollapsibleExpanded("hotbar_split", a == HudAlignment.HOTBAR_SPLIT);
        });

        displaySec.addCollapsibleGroup("hotbar_split", workingCopy.alignment == HudAlignment.HOTBAR_SPLIT, 8, sub -> {
            var splitModeItems = List.of(
                new DropdownItem<>(HotbarSplitMode.ARMOR_2_AND_2, "2 + 2 Armor", null),
                new DropdownItem<>(HotbarSplitMode.ARMOR_LEFT_HANDS_RIGHT, "Armor | Hands", null)
            );
            sub.addDropdown("Split Style", splitModeItems, workingCopy.hotbarSplitMode, m -> {
                workingCopy.hotbarSplitMode = m;
                onSettingChanged();
            });

            sub.addSlider("Hotbar Gap", 0, 24, workingCopy.hotbarSplitGap, 4,
                val -> String.format(Locale.ROOT, "%.0f px", val),
                val -> {
                    workingCopy.hotbarSplitGap = (int) Math.round(val);
                    onSettingChanged();
                });
        });

        displaySec.addSlider("HUD Scale", 0.5, 2.5, workingCopy.scale, 1.0,
            val -> String.format(Locale.ROOT, "%.2fx", val),
            val -> {
                workingCopy.scale = val.floatValue();
                onSettingChanged();
            });

        displaySec.addSlider("Rotation", 0, 360, workingCopy.rotation, 0,
            val -> String.format(Locale.ROOT, "%.0f deg", val),
            val -> {
                workingCopy.rotation = val.floatValue();
                onSettingChanged();
            });

        displaySec.addSlider("Slot Spacing", 0, 12, workingCopy.spacing, 1,
            val -> String.format(Locale.ROOT, "%.0f px", val),
            val -> {
                workingCopy.spacing = (int) Math.round(val);
                onSettingChanged();
            });

        displaySec.addSlider("Slot Padding", 0, 8, workingCopy.padding, 0,
            val -> String.format(Locale.ROOT, "%.0f px", val),
            val -> {
                workingCopy.padding = (int) Math.round(val);
                onSettingChanged();
            });

        ConfigSection armorSlotsSec = layoutTab.addSection("Armor Slots", "Toggle visibility for individual armor pieces");
        armorSlotsSec.addToggle("Show Helmet", workingCopy.showHelmet, v -> {
            workingCopy.showHelmet = v;
            onSettingChanged();
        });
        armorSlotsSec.addToggle("Show Chestplate", workingCopy.showChestplate, v -> {
            workingCopy.showChestplate = v;
            onSettingChanged();
        });
        armorSlotsSec.addToggle("Show Leggings", workingCopy.showLeggings, v -> {
            workingCopy.showLeggings = v;
            onSettingChanged();
        });
        armorSlotsSec.addToggle("Show Boots", workingCopy.showBoots, v -> {
            workingCopy.showBoots = v;
            onSettingChanged();
        });
        armorSlotsSec.addToggle("Reverse Armor Order", workingCopy.reverseArmorOrder, v -> {
            workingCopy.reverseArmorOrder = v;
            onSettingChanged();
        });

        ConfigSection bgSec = layoutTab.addSection("Background & Outline", "Slot appearance, opacity, and borders");
        bgSec.addToggle("Item Background", workingCopy.showBackground, v -> {
            workingCopy.showBackground = v;
            onSettingChanged();
        });

        bgSec.addSlider("Background Opacity", 0.0, 1.0, workingCopy.backgroundOpacity, 0.35,
            val -> String.format(Locale.ROOT, "%.0f%%", val * 100),
            val -> {
                workingCopy.backgroundOpacity = val.floatValue();
                onSettingChanged();
            });

        bgSec.addToggle("Vanilla Style", workingCopy.isVanillaStyle(), v -> {
            workingCopy.setVanillaStyle(v);
            onSettingChanged();
        });

        ConfigSection posSec = layoutTab.addSection("HUD Position", "Drag and drop positioning on screen");
        posSec.addButton("Drag & Drop Reposition HUD", b -> openMoveHudScreen());

        ConfigTab durTab = addTab("Durability");

        ConfigSection readoutSec = durTab.addSection("Durability Readout", "Text format, scale, and numeric values");
        var modeItems = List.of(
            new DropdownItem<>(DurabilityMode.PERCENTAGE, "Percentage (%)", null),
            new DropdownItem<>(DurabilityMode.NUMERIC, "Numeric", null),
            new DropdownItem<>(DurabilityMode.CURRENT_MAX, "Current / Max", null),
            new DropdownItem<>(DurabilityMode.NONE, "Off (Hidden)", null)
        );
        readoutSec.addDropdown("Durability Display", modeItems, workingCopy.durabilityMode, m -> {
            workingCopy.durabilityMode = m;
            onSettingChanged();
        });

        readoutSec.addToggle("Hide Text at Full Durability", workingCopy.hideWhenFullDurability, v -> {
            workingCopy.hideWhenFullDurability = v;
            onSettingChanged();
        });

        var posItems = List.of(
            new DropdownItem<>(DurabilityTextPosition.RIGHT, "Right", null),
            new DropdownItem<>(DurabilityTextPosition.LEFT, "Left", null),
            new DropdownItem<>(DurabilityTextPosition.BELOW, "Below", null)
        );
        readoutSec.addDropdown("Text Position", posItems, workingCopy.durabilityTextPosition, p -> {
            workingCopy.durabilityTextPosition = p;
            onSettingChanged();
        });

        var warnPosItems = List.of(
            new DropdownItem<>(WarningPosition.AUTO, "Auto", null),
            new DropdownItem<>(WarningPosition.ABOVE, "Above", null),
            new DropdownItem<>(WarningPosition.BELOW, "Below", null),
            new DropdownItem<>(WarningPosition.LEFT, "Left", null),
            new DropdownItem<>(WarningPosition.RIGHT, "Right", null)
        );
        readoutSec.addDropdown("Warning Position", warnPosItems, workingCopy.warningPosition, p -> {
            workingCopy.warningPosition = p;
            onSettingChanged();
        });

        readoutSec.addSlider("Text Scale", 0.5, 1.5, workingCopy.durabilityTextScale, 1.0,
            val -> String.format(Locale.ROOT, "%.2fx", val),
            val -> {
                workingCopy.durabilityTextScale = Math.round(val.floatValue() * 100.0f) / 100.0f;
                onSettingChanged();
            });

        ConfigSection barSec = durTab.addSection("Durability Bar & Color", "Progress bars and dynamic coloring");
        barSec.addToggle("Show Durability Bar", workingCopy.showDurabilityBar, v -> {
            workingCopy.showDurabilityBar = v;
            onSettingChanged();
        });

        barSec.addToggle("Hide Bar at Full Durability", workingCopy.hideDurabilityBarAtFull, v -> {
            workingCopy.hideDurabilityBarAtFull = v;
            onSettingChanged();
        });

        barSec.addToggle("Colored Text (Match Bar)", workingCopy.matchTextColorToBar, v -> {
            workingCopy.matchTextColorToBar = v;
            onSettingChanged();
        });

        ConfigSection customColorSec = durTab.addSection("Custom Color Thresholds", "Override durability bar and text colors by percentage");
        customColorSec.addToggle("Use Custom Colors", workingCopy.customDurabilityColors, v -> {
            workingCopy.customDurabilityColors = v;
            onSettingChanged();
        });

        final SmoothSlider[] thresholdSliders = new SmoothSlider[3];
        addThresholdSlider(customColorSec, "High Threshold", 3, 99, 60,
            () -> workingCopy.thresholdHigh,
            val -> updateThreshold(thresholdSliders, 0, val),
            s -> thresholdSliders[0] = s);

        addColorRow(customColorSec, "High Color", "High Durability Color",
            () -> workingCopy.colorHigh, c -> workingCopy.colorHigh = c);

        addThresholdSlider(customColorSec, "Medium Threshold", 2, 98, 40,
            () -> workingCopy.thresholdMedium,
            val -> updateThreshold(thresholdSliders, 1, val),
            s -> thresholdSliders[1] = s);

        addColorRow(customColorSec, "Medium Color", "Medium Durability Color",
            () -> workingCopy.colorMedium, c -> workingCopy.colorMedium = c);

        addThresholdSlider(customColorSec, "Low Threshold", 1, 97, 20,
            () -> workingCopy.thresholdLow,
            val -> updateThreshold(thresholdSliders, 2, val),
            s -> thresholdSliders[2] = s);

        addColorRow(customColorSec, "Low Color", "Low Durability Color",
            () -> workingCopy.colorLow, c -> workingCopy.colorLow = c);

        addColorRow(customColorSec, "Critical (< Low) Color", "Critical Durability Color",
            () -> workingCopy.colorCritical, c -> workingCopy.colorCritical = c);

        ConfigTab handsTab = addTab("Hand Slots");

        ConfigSection mainhandSec = handsTab.addSection("Main Hand Slot", "Display held item in primary hand");
        mainhandSec.addToggle("Show Main Hand", workingCopy.showMainHandItem, v -> {
            workingCopy.showMainHandItem = v;
            onSettingChanged();
        });

        mainhandSec.addToggle("Tools & Weapons Only", workingCopy.mainHandToolsOnly, v -> {
            workingCopy.mainHandToolsOnly = v;
            onSettingChanged();
        });

        var handPosItems = List.of(
            new DropdownItem<>(MainHandPosition.ABOVE, "Above Armor", null),
            new DropdownItem<>(MainHandPosition.BELOW, "Below Armor", null)
        );
        mainhandSec.addDropdown("Main Hand Position", handPosItems, workingCopy.mainHandPosition, p -> {
            workingCopy.mainHandPosition = p;
            onSettingChanged();
        });

        ConfigSection offhandSec = handsTab.addSection("Off-Hand Slot", "Display shield or held secondary item");
        offhandSec.addToggle("Show Offhand", workingCopy.showOffhandItem, v -> {
            workingCopy.showOffhandItem = v;
            onSettingChanged();
        });
        offhandSec.addDropdown("Offhand Position", handPosItems, workingCopy.offhandPosition, p -> {
            workingCopy.offhandPosition = p;
            onSettingChanged();
        });

        ConfigSection handCountsSec = handsTab.addSection("Hand Item Counts", "Ammo, totem, and stack counters in the readout slot");
        handCountsSec.addToggle("Show Stack Count (Hand Items)", workingCopy.showStackCount, v -> {
            workingCopy.showStackCount = v;
            onSettingChanged();
        });
        handCountsSec.addToggle("Count Total in Inventory", workingCopy.countMatchingInventoryItems, v -> {
            workingCopy.countMatchingInventoryItems = v;
            onSettingChanged();
        });
        handCountsSec.addToggle("Bow / Crossbow Arrow Count", workingCopy.showBowArrowCount, v -> {
            workingCopy.showBowArrowCount = v;
            onSettingChanged();
        });
        handCountsSec.addToggle("Show Next Ammo Icon", workingCopy.showBowAmmoIcon, v -> {
            workingCopy.showBowAmmoIcon = v;
            onSettingChanged();
        });
        handCountsSec.addToggle("Total Totem Count", workingCopy.showTotemCount, v -> {
            workingCopy.showTotemCount = v;
            onSettingChanged();
        });

        ConfigTab warningsTab = addTab("Warnings");

        ConfigSection alertsSec = warningsTab.addSection("Durability Alerts", "Item break warnings and sound cues");
        alertsSec.addToggle("Durability Warning", workingCopy.durabilityWarning, v -> {
            workingCopy.durabilityWarning = v;
            onSettingChanged();
        });

        alertsSec.addToggle("Blink / Pulse Low Durability", workingCopy.pulseLowDurabilityIcon, v -> {
            workingCopy.pulseLowDurabilityIcon = v;
            onSettingChanged();
        });

        alertsSec.addSlider("Pulse Speed", 0.5, 3.0, workingCopy.pulseSpeed, 1.0,
            val -> String.format(Locale.ROOT, "%.1fx", val),
            val -> {
                workingCopy.pulseSpeed = Math.round(val.floatValue() * 10.0f) / 10.0f;
                onSettingChanged();
            });

        alertsSec.addToggle("Play Break Sound", workingCopy.playBreakSound, v -> {
            workingCopy.playBreakSound = v;
            onSettingChanged();
        });

        addLabeledControlRow(alertsSec, "Sound Plays", 52, (ctrlX, rowY, ctrlW) ->
            new NumberStepperWidget(ctrlX, rowY + 2, ctrlW, 17, 1, 99, workingCopy.breakSoundCount, v -> {
                workingCopy.breakSoundCount = v;
                onSettingChanged();
            }));

        alertsSec.addSlider("Sound Interval", 0.1, 10.0, workingCopy.breakSoundInterval, 1.0,
            val -> String.format(Locale.ROOT, "%.1fs", val),
            val -> {
                workingCopy.breakSoundInterval = Math.round(val.floatValue() * 10.0f) / 10.0f;
                onSettingChanged();
            });

        addLabeledControlRow(alertsSec, "Test Sound", 64, (ctrlX, rowY, ctrlW) ->
            new com.astrolddd.vanadium.widget.RoundedButton(
                ctrlX, rowY + 2, ctrlW, 17, Component.literal("Play"),
                b -> CleanHudClient.triggerWarningSoundBurst(workingCopy.breakSoundCount, workingCopy.breakSoundInterval)
            ));

        alertsSec.addSlider("Warning At", 1, 100, workingCopy.durabilityWarningThreshold, 20,
            val -> String.format(Locale.ROOT, "%.0f%%", val),
            val -> {
                workingCopy.durabilityWarningThreshold = (int) Math.round(val);
                onSettingChanged();
            });

        ConfigSection vanillaSec = warningsTab.addSection("Vanilla Integration", "Vanilla armor bar replacement settings");
        vanillaSec.addToggle("Hide Vanilla Armor Bar", workingCopy.hideVanillaArmorBar, v -> {
            workingCopy.hideVanillaArmorBar = v;
            onSettingChanged();
        });

        ConfigTab extrasTab = addTab("Extras");

        ConfigSection extrasSec = extrasTab.addSection("Extras", "Additional HUD visibility behavior");
        extrasSec.addToggle("Hide in Spectator Mode", workingCopy.hideInSpectator, v -> {
            workingCopy.hideInSpectator = v;
            onSettingChanged();
        });

        ConfigTab guiTab = addTab("GUI");

        ConfigSection windowSec = guiTab.addSection("Window Appearance", "Scale and transparency of the configuration window");

        windowSec.addSlider("GUI Size", 0.70, 1.30, workingCopy.guiScale, 1.00,
            val -> String.format(Locale.ROOT, "%.0f%%", val * 100),
            val -> {
                workingCopy.guiScale = val.floatValue();
                setGuiScaleMultiplier(workingCopy.guiScale);
                onSettingChanged();
            });

        double currentOpacity = UiTheme.isModernStyle() ? UiTheme.getTransparency() : workingCopy.guiOpacity;
        double defaultOpacity = UiTheme.isModernStyle() ? 0.85 : 0.80;
        windowSec.addSlider("Transparency Level", 0.20, 1.00, currentOpacity, defaultOpacity,
            val -> val >= 0.99 ? "100% (Opaque)" : String.format(Locale.ROOT, "%.0f%%", val * 100),
            val -> {
                setWindowTransparency(val.floatValue());
                if (!UiTheme.isModernStyle()) {
                    workingCopy.guiOpacity = val.floatValue();
                }
                onSettingChanged();
            });
    }

    @FunctionalInterface
    private interface ControlFactory {
        Widget create(int x, int y, int width);
    }

    @FunctionalInterface
    private interface RowWidgetFactory {
        List<Widget> create(int x, int y, int width);
    }

    private Widget createLabelWidget(int x, int y, int width, String label) {
        return new Widget(x, y, width, 23) {
            @Override
            public void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
                Font f = Minecraft.getInstance().font;
                g.text(f, UiTheme.text(label), this.x, this.y + 5, UiTheme.TEXT_PRIMARY, false);
            }
        };
    }

    private void addEntryRow(ConfigSection sec, String label, RowWidgetFactory factory) {
        sec.getEntries().add(new ConfigEntry() {
            @Override
            public String label() {
                return label;
            }

            @Override
            public int getHeight() {
                return 23;
            }

            @Override
            public List<Widget> createWidgets(int x, int y, int width) {
                return factory.create(x, y, width);
            }
        });
    }

    private void addLabeledControlRow(ConfigSection sec, String label, int controlWidth, ControlFactory controlFactory) {
        addEntryRow(sec, label, (x, y, width) -> {
            int labelW = width - controlWidth - 8;
            Widget labelWidget = createLabelWidget(x, y, labelW, label);
            Widget control = controlFactory.create(x + width - controlWidth, y, controlWidth);
            return List.of(labelWidget, control);
        });
    }

    private void updateThreshold(SmoothSlider[] sliders, int changedIndex, int val) {
        int prevHigh = workingCopy.thresholdHigh;
        int prevMed = workingCopy.thresholdMedium;
        int prevLow = workingCopy.thresholdLow;
        int high = prevHigh;
        int med = prevMed;
        int low = prevLow;
        if (changedIndex == 0) {
            high = Math.clamp(val, 3, 99);
            if (med >= high) med = high - 1;
            if (low >= med) low = med - 1;
        } else if (changedIndex == 1) {
            med = Math.clamp(val, 2, 98);
            if (high <= med) high = med + 1;
            if (low >= med) low = med - 1;
        } else {
            low = Math.clamp(val, 1, 97);
            if (med <= low) med = low + 1;
            if (high <= med) high = med + 1;
        }
        workingCopy.thresholdHigh = high;
        workingCopy.thresholdMedium = med;
        workingCopy.thresholdLow = low;
        if (high != prevHigh && changedIndex != 0 && sliders[0] != null) sliders[0].setValue(high);
        if (med != prevMed && changedIndex != 1 && sliders[1] != null) sliders[1].setValue(med);
        if (low != prevLow && changedIndex != 2 && sliders[2] != null) sliders[2].setValue(low);
        onSettingChanged();
    }

    private void addThresholdSlider(ConfigSection sec, String label, int min, int max, int defVal,
                                    IntSupplier getter, IntConsumer setter, java.util.function.Consumer<SmoothSlider> refConsumer) {
        addEntryRow(sec, label, (x, y, width) -> {
            Minecraft mc = Minecraft.getInstance();
            Font font = mc != null ? mc.font : null;
            int textW = font != null ? font.width(UiTheme.text(label)) : 70;
            int valTextBudget = 40;
            int trackW = Math.clamp((long) width - textW - 14 - valTextBudget, 48, 96);
            int sliderX = x + width - trackW - valTextBudget;
            int labelW = sliderX - x - 6;
            Widget labelWidget = createLabelWidget(x, y, labelW, label);
            SmoothSlider slider = new SmoothSlider(
                sliderX, y + 3, trackW, 15, min, max, getter.getAsInt(), defVal,
                val -> String.format(Locale.ROOT, "%.0f%%", val),
                v -> setter.accept((int) Math.round(v))
            );
            slider.setIntegerMode(true);
            slider.setAccessibleLabel(label);
            refConsumer.accept(slider);
            return List.of(labelWidget, slider);
        });
    }

    private void addColorRow(ConfigSection sec, String label, String pickerTitle, IntSupplier getter, IntConsumer setter) {
        addLabeledControlRow(sec, label, 68, (ctrlX, rowY, ctrlW) -> {
            ColorButton btn = new ColorButton(
                ctrlX, rowY + 3, ctrlW, 17, getter.getAsInt(),
                b -> openColorPicker(pickerTitle, getter.getAsInt(), b, setter)
            );
            btn.setAccessibleLabel(label);
            return btn;
        });
    }

    public static HudLayoutScreen createHudLayoutScreen(Screen parent, ArmorHudConfig targetConfig, Runnable onSave) {
        Minecraft mc = Minecraft.getInstance();
        int initialW = (mc != null && mc.getWindow() != null && mc.getWindow().getGuiScaledWidth() > 0)
            ? mc.getWindow().getGuiScaledWidth() : 854;
        int initialH = (mc != null && mc.getWindow() != null && mc.getWindow().getGuiScaledHeight() > 0)
            ? mc.getWindow().getGuiScaledHeight() : 480;
        int[] screenSize = { initialW, initialH };

        if (targetConfig.alignment == HudAlignment.HOTBAR_SPLIT) {
            List<Integer> orderedSlots = ArmorHudRenderer.getOrderedSplitSlotsForEditor(targetConfig);
            List<HudElement> splitElements = new java.util.ArrayList<>(orderedSlots.size());
            String initialId = null;
            for (int slotIdx : orderedSlots) {
                String id = ArmorHudRenderer.splitSlotId(slotIdx);
                String label = ArmorHudRenderer.splitSlotLabel(slotIdx);
                if (initialId == null || slotIdx == 2) {
                    initialId = id;
                }
                splitElements.add(HudElement.builder(id, label)
                    .minVisiblePx(ArmorHudRenderer.MIN_VISIBLE_PX)
                    .bounds((sw, sh) -> {
                        screenSize[0] = sw;
                        screenSize[1] = sh;
                        List<ItemStack> stacks = ArmorHudRenderer.editorSplitPreviewStacks(targetConfig);
                        ArmorHudRenderer.SplitSlotPlacement p = ArmorHudRenderer.resolveSplitSlotPlacement(targetConfig, stacks, slotIdx, sw, sh, true);
                        return p != null ? new HudRect(p.x(), p.y(), p.width(), p.height()) : new HudRect(0, 0, 18, 18);
                    })
                    .position(
                        () -> {
                            List<ItemStack> stacks = ArmorHudRenderer.editorSplitPreviewStacks(targetConfig);
                            ArmorHudRenderer.SplitSlotPlacement p = ArmorHudRenderer.resolveSplitSlotPlacement(targetConfig, stacks, slotIdx, screenSize[0], screenSize[1], true);
                            return p != null ? p.x() : 0;
                        },
                        x -> {
                            List<ItemStack> stacks = ArmorHudRenderer.editorSplitPreviewStacks(targetConfig);
                            ArmorHudRenderer.SplitSlotPlacement p = ArmorHudRenderer.resolveSplitSlotPlacement(targetConfig, stacks, slotIdx, screenSize[0], screenSize[1], true);
                            int defX = p != null ? p.defaultX() : 0;
                            targetConfig.setSplitSlotOffsetX(slotIdx, x - defX);
                        },
                        () -> {
                            List<ItemStack> stacks = ArmorHudRenderer.editorSplitPreviewStacks(targetConfig);
                            ArmorHudRenderer.SplitSlotPlacement p = ArmorHudRenderer.resolveSplitSlotPlacement(targetConfig, stacks, slotIdx, screenSize[0], screenSize[1], true);
                            return p != null ? p.y() : 0;
                        },
                        y -> {
                            List<ItemStack> stacks = ArmorHudRenderer.editorSplitPreviewStacks(targetConfig);
                            ArmorHudRenderer.SplitSlotPlacement p = ArmorHudRenderer.resolveSplitSlotPlacement(targetConfig, stacks, slotIdx, screenSize[0], screenSize[1], true);
                            int defY = p != null ? p.defaultY() : 0;
                            targetConfig.setSplitSlotOffsetY(slotIdx, y - defY);
                        }
                    )
                    .resizable(
                        () -> targetConfig.scale,
                        s -> targetConfig.scale = Math.round(Math.clamp(s, 0.50f, 2.50f) * 100.0f) / 100.0f,
                        0.50f,
                        2.50f,
                        1.0f,
                        val -> String.format(Locale.ROOT, "%.2fx", val)
                    )
                    .renderer((g, ctx) -> {
                        int sw = g.guiWidth() > 0 ? g.guiWidth() : screenSize[0];
                        int sh = g.guiHeight() > 0 ? g.guiHeight() : screenSize[1];
                        screenSize[0] = sw;
                        screenSize[1] = sh;
                        List<ItemStack> stacks = ArmorHudRenderer.editorSplitPreviewStacks(targetConfig);
                        ArmorHudRenderer.renderSingleSplitSlot(g, targetConfig, stacks, slotIdx, sw, sh, true);
                    })
                    .onReset(() -> targetConfig.resetSplitSlotOffset(slotIdx))
                    .build());
            }

            return new HudLayoutScreen(
                parent,
                Component.translatable("screen.cleanhud.reposition"),
                splitElements,
                initialId,
                onSave,
                () -> {
                    targetConfig.resetAllSplitSlotOffsets();
                    targetConfig.scale = 1.0f;
                },
                (g, screen) -> {
                    int sw = g.guiWidth() > 0 ? g.guiWidth() : screenSize[0];
                    int sh = g.guiHeight() > 0 ? g.guiHeight() : screenSize[1];
                    screenSize[0] = sw;
                    screenSize[1] = sh;
                    List<ItemStack> stacks = ArmorHudRenderer.editorSplitPreviewStacks(targetConfig);
                    ArmorHudRenderer.drawHotbarReference(g, sw, sh, !stacks.get(0).isEmpty(), ArmorHudRenderer.isOffhandOnLeft());
                }
            );
        }

        HudElement armorHudElement = HudElement.builder("armor_hud", "Armor HUD")
            .minVisiblePx(ArmorHudRenderer.MIN_VISIBLE_PX)
            .bounds((sw, sh) -> {
                screenSize[0] = sw;
                screenSize[1] = sh;
                List<ItemStack> stacks = ArmorHudRenderer.previewStacks(targetConfig);
                ArmorHudRenderer.HudBounds b = ArmorHudRenderer.visualBounds(targetConfig, stacks, sw, sh);
                return new HudRect(b.x(), b.y(), b.width(), b.height());
            })
            .position(
                () -> {
                    List<ItemStack> stacks = ArmorHudRenderer.previewStacks(targetConfig);
                    ArmorHudRenderer.HudBounds b = ArmorHudRenderer.visualBounds(targetConfig, stacks, screenSize[0], screenSize[1]);
                    return b.x() - b.offsetX();
                },
                x -> {
                    targetConfig.useRelativePosition = true;
                    targetConfig.posX = screenSize[0] > 0 ? (float) x / screenSize[0] : 0.0f;
                },
                () -> {
                    List<ItemStack> stacks = ArmorHudRenderer.previewStacks(targetConfig);
                    ArmorHudRenderer.HudBounds b = ArmorHudRenderer.visualBounds(targetConfig, stacks, screenSize[0], screenSize[1]);
                    return b.y() - b.offsetY();
                },
                y -> {
                    targetConfig.useRelativePosition = true;
                    targetConfig.posY = screenSize[1] > 0 ? (float) y / screenSize[1] : 0.0f;
                }
            )
            .resizable(
                () -> targetConfig.scale,
                s -> targetConfig.scale = Math.round(Math.clamp(s, 0.50f, 2.50f) * 100.0f) / 100.0f,
                0.50f,
                2.50f,
                1.0f,
                val -> String.format(Locale.ROOT, "%.2fx", val)
            )
            .renderer((g, ctx) -> {
                int sw = g.guiWidth() > 0 ? g.guiWidth() : screenSize[0];
                int sh = g.guiHeight() > 0 ? g.guiHeight() : screenSize[1];
                screenSize[0] = sw;
                screenSize[1] = sh;
                List<ItemStack> stacks = ArmorHudRenderer.previewStacks(targetConfig);
                ArmorHudRenderer.renderEditor(g, targetConfig, stacks, sw, sh);
            })
            .onReset(() -> {
                targetConfig.posX = 0.02f;
                targetConfig.posY = 0.55f;
                targetConfig.scale = 1.0f;
                targetConfig.useRelativePosition = true;
            })
            .build();

        return new HudLayoutScreen(
            parent,
            Component.translatable("screen.cleanhud.reposition"),
            List.of(armorHudElement),
            "armor_hud",
            onSave
        );
    }

    private void openMoveHudScreen() {
        if (minecraft != null) {
            BaseConfigScreen.openScreen(minecraft, createHudLayoutScreen(this, workingCopy, () -> {
                config.apply(workingCopy);
                ConfigManager.save();
            }));
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        boolean pickerActive = isColorPickerActive();
        super.extractRenderState(g, pickerActive ? -9999 : mouseX, pickerActive ? -9999 : mouseY, delta);
        if (pickerActive) {
            colorPickerDialog.render(g, width, height, mouseX, mouseY, delta);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (isColorPickerActive()) {
            return colorPickerDialog.mouseClicked(event, doubleClick);
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
        if (isColorPickerActive()) {
            return colorPickerDialog.mouseDragged(event, deltaX, deltaY);
        }
        return super.mouseDragged(event, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (isColorPickerActive()) {
            return colorPickerDialog.mouseReleased(event);
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (isColorPickerActive()) {
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (isColorPickerActive()) {
            int key = event != null ? event.key() : 0;
            if (key == InputCompat.KEY_ESCAPE) {
                colorPickerDialog.cancel();
                return true;
            }
            if (key == InputCompat.KEY_RETURN || key == InputCompat.KEY_NUMPADENTER) {
                colorPickerDialog.apply();
                return true;
            }
            colorPickerDialog.keyPressed(event);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (isColorPickerActive()) {
            colorPickerDialog.charTyped(event);
            return true;
        }
        return super.charTyped(event);
    }

    @Override
    public void removed() {
        if (isColorPickerActive()) {
            colorPickerDialog.cancel();
        }
        super.removed();
    }

    @Override
    protected void onSave() {
        config.apply(workingCopy);
        ConfigManager.save();
    }

    @Override
    protected void onResetDefaults() {
        workingCopy = new ArmorHudConfig();
        UiTheme.setDarkMode(workingCopy.darkTheme);
        UiTheme.initClassicTransparency(workingCopy.guiOpacity);
        if (UiTheme.isModernStyle()) {
            UiTheme.resetModernTransparency();
        }
        if (!UiTheme.isModernStyle()) {
            setWindowTransparency(workingCopy.guiOpacity);
        } else if (getThemeConfig() != null) {
            getThemeConfig().setTransparency(UiTheme.getTransparency());
        }
        setGuiScaleMultiplier(workingCopy.guiScale);
    }

    @Override
    protected void onStyleToggled(boolean modernStyle) {
        rebuildTabs();
    }

    @Override
    protected void onThemeToggled(boolean isDark) {
        config.darkTheme = isDark;
        workingCopy.darkTheme = isDark;
        ConfigManager.save();
    }
}
