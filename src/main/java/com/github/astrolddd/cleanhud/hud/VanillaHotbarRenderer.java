package com.github.astrolddd.cleanhud.hud;

import com.github.astrolddd.cleanhud.config.ArmorHudConfig;
import com.github.astrolddd.cleanhud.config.DurabilityMode;
import com.github.astrolddd.cleanhud.config.DurabilityTextPosition;
import com.github.astrolddd.cleanhud.config.HudAlignment;
import com.github.astrolddd.cleanhud.config.MainHandPosition;
import com.github.astrolddd.cleanhud.config.WarningPosition;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

final class VanillaHotbarRenderer {
	private static final int SLOT_SIZE = 22;
	private static final int SLOT_STEP = 20;
	private static final int ITEM_SIZE = 16;
	private static final int ITEM_INSET = 3;

	private static final Identifier HOTBAR_SPRITE = Identifier.fromNamespaceAndPath("minecraft", "hud/hotbar");

	private static final Identifier SILHOUETTE_HELMET = Identifier.fromNamespaceAndPath("minecraft", "container/slot/helmet");
	private static final Identifier SILHOUETTE_CHEST = Identifier.fromNamespaceAndPath("minecraft", "container/slot/chestplate");
	private static final Identifier SILHOUETTE_LEGS = Identifier.fromNamespaceAndPath("minecraft", "container/slot/leggings");
	private static final Identifier SILHOUETTE_BOOTS = Identifier.fromNamespaceAndPath("minecraft", "container/slot/boots");
	private static final Identifier SILHOUETTE_OFFHAND = Identifier.fromNamespaceAndPath("minecraft", "container/slot/shield");
	private static final Identifier SILHOUETTE_MAINHAND = Identifier.fromNamespaceAndPath("minecraft", "container/slot/sword");

	private record VanillaSlot(int slotIndex, EquipmentSlot slotType, ItemStack stack, Identifier emptySilhouette, int offsetIndex) { }
	private record WarningPos(int x, int y, boolean verticalBob) { }

	private VanillaHotbarRenderer() { }

	static int slotsAbove(ArmorHudConfig config, List<ItemStack> stacks) {
		return slotsAbove(config, stacks, true);
	}

	static int slotsAbove(ArmorHudConfig config, List<ItemStack> stacks, boolean editor) {
		if (stacks == null || stacks.size() < 6) return 0;
		int count = 0;
		if (isOffhandVisible(config, stacks, editor)) {
			count++;
		}
		if (isMainhandVisible(config, stacks, editor) && config.mainHandPosition == MainHandPosition.ABOVE) {
			count++;
		}
		return count;
	}

	private static boolean isOffhandVisible(ArmorHudConfig config, List<ItemStack> stacks, boolean editor) {
		ItemStack offhand = stacks.get(0);
		return config.showOffhandItem
			&& !offhand.isEmpty()
			&& !ArmorHudRenderer.isFullDurabilityHidden(config, offhand, editor);
	}

	private static boolean isMainhandVisible(ArmorHudConfig config, List<ItemStack> stacks, boolean editor) {
		ItemStack mainhand = stacks.get(1);
		return config.showMainHandItem
			&& (!config.mainHandToolsOnly || ArmorHudRenderer.isToolOrWeapon(mainhand))
			&& !mainhand.isEmpty()
			&& !ArmorHudRenderer.isFullDurabilityHidden(config, mainhand, editor);
	}

	static List<VanillaSlot> collectSlots(ArmorHudConfig config, List<ItemStack> stacks) {
		return collectSlots(config, stacks, true);
	}

	static List<VanillaSlot> collectSlots(ArmorHudConfig config, List<ItemStack> stacks, boolean editor) {
		if (stacks == null || stacks.size() < 6) return List.of();

		boolean offhandVisible = isOffhandVisible(config, stacks, editor);
		boolean mainhandVisible = isMainhandVisible(config, stacks, editor);

		List<VanillaSlot> result = new ArrayList<>(6);

		int slotsAbove = 0;
		if (offhandVisible) {
			slotsAbove++;
		}
		if (mainhandVisible && config.mainHandPosition == MainHandPosition.ABOVE) {
			slotsAbove++;
		}

		int aboveOffset = -slotsAbove;
		if (mainhandVisible && config.mainHandPosition == MainHandPosition.ABOVE) {
			result.add(new VanillaSlot(1, EquipmentSlot.MAINHAND, stacks.get(1), SILHOUETTE_MAINHAND, aboveOffset++));
		}
		if (offhandVisible) {
			result.add(new VanillaSlot(0, EquipmentSlot.OFFHAND, stacks.get(0), SILHOUETTE_OFFHAND, aboveOffset++));
		}

		EquipmentSlot[] armorTypes = { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET };
		Identifier[] silhouettes = { SILHOUETTE_HELMET, SILHOUETTE_CHEST, SILHOUETTE_LEGS, SILHOUETTE_BOOTS };
		int armorOffset = 0;
		for (int a = 0; a < 4; a++) {
			int stackIdx = 2 + a;
			if (!ArmorHudRenderer.isArmorSlotEnabled(config, stackIdx) && !(editor && ArmorHudRenderer.allSlotsDisabled(config))) {
				continue;
			}
			ItemStack armorStack = stacks.get(stackIdx);
			if (ArmorHudRenderer.isFullDurabilityHidden(config, armorStack, editor)) {
				continue;
			}
			result.add(new VanillaSlot(stackIdx, armorTypes[a], armorStack, silhouettes[a], armorOffset++));
		}

		if (mainhandVisible && config.mainHandPosition == MainHandPosition.BELOW) {
			result.add(new VanillaSlot(1, EquipmentSlot.MAINHAND, stacks.get(1), SILHOUETTE_MAINHAND, armorOffset));
		}

		return result;
	}

	static int measureLength(int slotCount) {
		return Math.max(1, slotCount) * SLOT_STEP + 2;
	}

	static int measureWidth(ArmorHudConfig config, List<ItemStack> stacks) {
		return measureWidth(config, stacks, true);
	}

	static int measureWidth(ArmorHudConfig config, List<ItemStack> stacks, boolean editor) {
		int count = collectSlots(config, stacks, editor).size();
		return config.alignment == HudAlignment.VERTICAL ? SLOT_SIZE : measureLength(count);
	}

	static int measureHeight(ArmorHudConfig config, List<ItemStack> stacks) {
		return measureHeight(config, stacks, true);
	}

	static int measureHeight(ArmorHudConfig config, List<ItemStack> stacks, boolean editor) {
		int count = collectSlots(config, stacks, editor).size();
		return config.alignment == HudAlignment.VERTICAL ? measureLength(count) : SLOT_SIZE;
	}

	static int measureVisualWidth(ArmorHudConfig config, List<ItemStack> stacks) {
		return measureVisualWidth(config, stacks, true);
	}

	static int measureVisualWidth(ArmorHudConfig config, List<ItemStack> stacks, boolean editor) {
		return ArmorHudRenderer.rotatedWidth(config, measureWidth(config, stacks, editor), measureHeight(config, stacks, editor));
	}

	static int measureVisualHeight(ArmorHudConfig config, List<ItemStack> stacks) {
		return measureVisualHeight(config, stacks, true);
	}

	static int measureVisualHeight(ArmorHudConfig config, List<ItemStack> stacks, boolean editor) {
		return ArmorHudRenderer.rotatedHeight(config, measureWidth(config, stacks, editor), measureHeight(config, stacks, editor));
	}

	private static ArmorHudRenderer.LocalBounds measureLocalBounds(ArmorHudConfig config, List<ItemStack> stacks, boolean editor) {
		List<VanillaSlot> slots = collectSlots(config, stacks, editor);
		if (slots.isEmpty()) {
			int visualW = Math.max(1, measureVisualWidth(config, stacks, editor));
			int visualH = Math.max(1, measureVisualHeight(config, stacks, editor));
			return new ArmorHudRenderer.LocalBounds(0, 0, visualW, visualH);
		}
		int slotCount = slots.size();
		int totalLength = measureLength(slotCount);
		int slotsAbove = slotsAbove(config, stacks, editor);
		int topOffset = -slotsAbove * SLOT_STEP;
		double minX = config.alignment == HudAlignment.HORIZONTAL ? topOffset : 0;
		double maxX = config.alignment == HudAlignment.HORIZONTAL ? topOffset + totalLength : SLOT_SIZE;
		double minY = config.alignment == HudAlignment.VERTICAL ? topOffset : 0;
		double maxY = config.alignment == HudAlignment.VERTICAL ? topOffset + totalLength : SLOT_SIZE;

		Font font = Minecraft.getInstance().font;
		float textScale = config.durabilityTextScale;
		int textHeight = (int) Math.ceil(9 * textScale);

		for (VanillaSlot slot : slots) {
			int itemX = config.alignment == HudAlignment.HORIZONTAL ? slot.offsetIndex() * SLOT_STEP + ITEM_INSET : ITEM_INSET;
			int itemY = config.alignment == HudAlignment.HORIZONTAL ? ITEM_INSET : slot.offsetIndex() * SLOT_STEP + ITEM_INSET;
			if (!slot.stack.isEmpty()) {
				if (warning(config, slot.stack)) {
					WarningPos wp = resolveWarningPos(config, slot.slotIndex(), slot.stack, itemX, itemY, font);
					minX = Math.min(minX, wp.x() - 2);
					maxX = Math.max(maxX, wp.x() + 11);
					minY = Math.min(minY, wp.y() - 2);
					maxY = Math.max(maxY, wp.y() + 11);
				}
				String text = ArmorHudRenderer.slotReadoutText(config, slot.slotIndex(), slot.stack);
				if (!text.isEmpty()) {
					int textWidth = Math.max(1, (int) Math.ceil(font.width(text) * textScale));
					int textX;
					int textY;
					if (config.alignment == HudAlignment.HORIZONTAL) {
						textX = itemX + (ITEM_SIZE - textWidth) / 2;
						textY = config.durabilityTextPosition == DurabilityTextPosition.LEFT ? -11 : 23;
					} else {
						textX = config.durabilityTextPosition == DurabilityTextPosition.LEFT ? -textWidth - 4 : SLOT_SIZE + 4;
						textY = itemY + Math.round((ITEM_SIZE - 8 * textScale) / 2f);
					}
					minX = Math.min(minX, textX);
					maxX = Math.max(maxX, textX + textWidth);
					minY = Math.min(minY, textY);
					maxY = Math.max(maxY, textY + textHeight);
				}
			}
		}

		double baseWidth = config.alignment == HudAlignment.VERTICAL ? SLOT_SIZE : totalLength;
		double baseHeight = config.alignment == HudAlignment.VERTICAL ? totalLength : SLOT_SIZE;
		return ArmorHudRenderer.computeRotatedBounds(minX, minY, maxX, maxY, baseWidth / 2.0, baseHeight / 2.0, config, true);
	}

	static ArmorHudRenderer.HudBounds visualBounds(ArmorHudConfig config, List<ItemStack> stacks, int screenWidth, int screenHeight) {
		return visualBounds(config, stacks, screenWidth, screenHeight, true);
	}

	static ArmorHudRenderer.HudBounds visualBounds(ArmorHudConfig config, List<ItemStack> stacks, int screenWidth, int screenHeight, boolean editor) {
		return ArmorHudRenderer.buildHudBounds(config, measureLocalBounds(config, stacks, editor), screenWidth, screenHeight);
	}

	static int renderX(ArmorHudConfig config, List<ItemStack> stacks, int screenWidth) {
		return renderX(config, stacks, screenWidth, true);
	}

	static int renderX(ArmorHudConfig config, List<ItemStack> stacks, int screenWidth, boolean editor) {
		return ArmorHudRenderer.clampOriginX(config, measureLocalBounds(config, stacks, editor), screenWidth);
	}

	static int renderY(ArmorHudConfig config, List<ItemStack> stacks, int screenHeight) {
		return renderY(config, stacks, screenHeight, true);
	}

	static int renderY(ArmorHudConfig config, List<ItemStack> stacks, int screenHeight, boolean editor) {
		return ArmorHudRenderer.clampOriginY(config, measureLocalBounds(config, stacks, editor), screenHeight);
	}

	static void render(GuiGraphicsExtractor graphics, ArmorHudConfig config, List<ItemStack> stacks, int screenWidth, int screenHeight, boolean editor) {
		if ((!editor && !config.enabled) || stacks == null || stacks.size() < 6) return;

		List<VanillaSlot> slots = collectSlots(config, stacks, editor);
		if (slots.isEmpty()) return;

		int slotCount = slots.size();
		int totalLength = measureLength(slotCount);
		int baseWidth = config.alignment == HudAlignment.VERTICAL ? SLOT_SIZE : totalLength;
		int baseHeight = config.alignment == HudAlignment.VERTICAL ? totalLength : SLOT_SIZE;

		int originX = renderX(config, stacks, screenWidth, editor);
		int originY = renderY(config, stacks, screenHeight, editor);

		int slotsAbove = slotsAbove(config, stacks, editor);
		int topOffset = -slotsAbove * SLOT_STEP;

		var pose = graphics.pose();
		pose.pushMatrix();
		pose.translate(originX, originY);
		pose.scale(config.scale, config.scale);

		if (config.rotation != 0.0f) {
			pose.translate(baseWidth / 2.0f, baseHeight / 2.0f);
			pose.rotate((float) Math.toRadians(config.rotation));
			pose.translate(-baseWidth / 2.0f, -baseHeight / 2.0f);
		}

		if (config.alignment == HudAlignment.HORIZONTAL) {
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, HOTBAR_SPRITE, 182, 22, 0, 0, topOffset, 0, totalLength - 3, 22);
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, HOTBAR_SPRITE, 182, 22, 179, 0, topOffset + totalLength - 3, 0, 3, 22);
		} else {
			pose.pushMatrix();
			pose.translate(SLOT_SIZE, topOffset);
			pose.rotate((float) Math.toRadians(90));
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, HOTBAR_SPRITE, 182, 22, 0, 0, 0, 0, totalLength - 3, 22);
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, HOTBAR_SPRITE, 182, 22, 179, 0, totalLength - 3, 0, 3, 22);
			pose.popMatrix();
		}

		int bob = (int) Math.round(Math.sin(System.currentTimeMillis() / 180.0) * 1.5);

		for (int i = 0; i < slotCount; i++) {
			VanillaSlot slot = slots.get(i);
			int itemX = config.alignment == HudAlignment.HORIZONTAL ? slot.offsetIndex() * SLOT_STEP + ITEM_INSET : ITEM_INSET;
			int itemY = config.alignment == HudAlignment.HORIZONTAL ? ITEM_INSET : slot.offsetIndex() * SLOT_STEP + ITEM_INSET;

			if (!slot.stack.isEmpty()) {
				ArmorHudRenderer.drawItemWithOptionalPulse(graphics, config, slot.stack, itemX, itemY, warning(config, slot.stack));
				drawDurabilityBar(graphics, config, slot.stack, itemX, itemY, editor);
				drawWarningAndText(graphics, config, slot.slotIndex(), slot.stack, itemX, itemY, bob);
			} else if (slot.emptySilhouette != null) {
				graphics.blitSprite(RenderPipelines.GUI_TEXTURED, slot.emptySilhouette, itemX, itemY, ITEM_SIZE, ITEM_SIZE);
			}
		}

		pose.popMatrix();
	}

	private static void drawDurabilityBar(GuiGraphicsExtractor g, ArmorHudConfig config, ItemStack stack, int itemX, int itemY, boolean editor) {
		if (!ArmorHudRenderer.shouldShowDurabilityBar(config, stack, editor)) return;
		float fraction = durability(stack);
		int barX = itemX + 2;
		int barY = itemY + 13;
		int fillWidth = Math.max(1, Math.round(12 * fraction));

		g.fill(barX, barY, barX + 12, barY + 2, 0xFF000000);
		g.fill(barX, barY, barX + fillWidth, barY + 1, ArmorHudRenderer.resolveDurabilityColor(config, fraction));
	}

	private static void drawWarningAndText(GuiGraphicsExtractor g, ArmorHudConfig config, int slotIndex, ItemStack stack, int itemX, int itemY, int bob) {
		Font font = Minecraft.getInstance().font;

		if (warning(config, stack)) {
			WarningPos wp = resolveWarningPos(config, slotIndex, stack, itemX, itemY, font);
			int warnX = wp.x() + (wp.verticalBob() ? 0 : bob);
			int warnY = wp.y() + (wp.verticalBob() ? bob : 0);
			ArmorHudRenderer.drawWarningMarker(g, warnX, warnY, config, false);
		}

		String text = ArmorHudRenderer.slotReadoutText(config, slotIndex, stack);
		if (!text.isEmpty()) {
			int color = ArmorHudRenderer.slotReadoutColor(config, stack);
			float textScale = config.durabilityTextScale;
			int textWidth = Math.max(1, (int) Math.ceil(font.width(text) * textScale));

			int textX;
			int textY;
			if (config.alignment == HudAlignment.HORIZONTAL) {
				textX = itemX + (ITEM_SIZE - textWidth) / 2;
				textY = config.durabilityTextPosition == DurabilityTextPosition.LEFT ? -11 : 23;
			} else {
				textX = config.durabilityTextPosition == DurabilityTextPosition.LEFT ? -textWidth - 4 : SLOT_SIZE + 4;
				textY = itemY + Math.round((ITEM_SIZE - 8 * textScale) / 2f);
			}

			drawScaledString(g, font, text, textX, textY, textScale, color);
		}
	}

	private static void drawScaledString(GuiGraphicsExtractor g, Font font, String text, int x, int y, float scale, int color) {
		var pose = g.pose();
		pose.pushMatrix();
		pose.translate(x, y);
		pose.scale(scale, scale);
		g.text(font, text, 0, 0, color, true);
		pose.popMatrix();
	}

	private static WarningPos resolveWarningPos(ArmorHudConfig config, int slotIndex, ItemStack stack, int itemX, int itemY, Font font) {
		String durText = ArmorHudRenderer.slotReadoutText(config, slotIndex, stack);
		boolean hasText = !durText.isEmpty();
		float textScale = config.durabilityTextScale;
		int textWidth = hasText ? Math.max(1, (int) Math.ceil(font.width(durText) * textScale)) : 0;
		int textHeight = (int) Math.ceil(9 * textScale);

		WarningPosition pos = config.warningPosition != null ? config.warningPosition : WarningPosition.AUTO;
		if (pos == WarningPosition.AUTO) {
			if (config.alignment == HudAlignment.HORIZONTAL) {
				pos = (hasText && config.durabilityTextPosition == DurabilityTextPosition.LEFT)
					? WarningPosition.BELOW
					: WarningPosition.ABOVE;
			} else {
				pos = (hasText && config.durabilityTextPosition == DurabilityTextPosition.LEFT)
					? WarningPosition.RIGHT
					: WarningPosition.LEFT;
			}
		}

		return switch (pos) {
			case LEFT -> {
				int warnX = config.alignment == HudAlignment.VERTICAL
					? ((hasText && config.durabilityTextPosition == DurabilityTextPosition.LEFT) ? (-textWidth - 4 - 12) : -12)
					: (itemX - 12);
				yield new WarningPos(warnX, itemY + (ITEM_SIZE - 9) / 2, false);
			}
			case RIGHT -> {
				int warnX = config.alignment == HudAlignment.VERTICAL
					? ((hasText && config.durabilityTextPosition != DurabilityTextPosition.LEFT) ? (SLOT_SIZE + 4 + textWidth + 3) : (SLOT_SIZE + 3))
					: (itemX + ITEM_SIZE + 3);
				yield new WarningPos(warnX, itemY + (ITEM_SIZE - 9) / 2, false);
			}
			case ABOVE -> {
				int warnY = config.alignment == HudAlignment.HORIZONTAL
					? ((hasText && config.durabilityTextPosition == DurabilityTextPosition.LEFT) ? -22 : -12)
					: (itemY - 12);
				yield new WarningPos(itemX + (ITEM_SIZE - 9) / 2, warnY, true);
			}
			case BELOW -> {
				int warnY = config.alignment == HudAlignment.HORIZONTAL
					? ((hasText && config.durabilityTextPosition != DurabilityTextPosition.LEFT) ? (23 + textHeight + 2) : (SLOT_SIZE + 3))
					: (itemY + ITEM_SIZE + 3);
				yield new WarningPos(itemX + (ITEM_SIZE - 9) / 2, warnY, true);
			}
			case AUTO -> new WarningPos(-12, itemY + (ITEM_SIZE - 9) / 2, false);
		};
	}

	private static boolean warning(ArmorHudConfig c, ItemStack s) {
		return c.durabilityWarning && s.isDamageableItem() && Math.ceil(durability(s) * 100) <= c.durabilityWarningThreshold;
	}

	private static float durability(ItemStack s) {
		return s.getMaxDamage() <= 0 ? 1f : 1f - (float) s.getDamageValue() / s.getMaxDamage();
	}
}
