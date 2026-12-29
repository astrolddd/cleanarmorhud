package com.github.astrolddd.cleanhud.hud;

import net.minecraft.client.renderer.RenderPipelines;
import com.github.astrolddd.cleanhud.config.ArmorHudConfig;
import com.github.astrolddd.cleanhud.config.DurabilityMode;
import com.github.astrolddd.cleanhud.config.DurabilityTextPosition;
import com.github.astrolddd.cleanhud.config.HotbarSplitMode;
import com.github.astrolddd.cleanhud.config.HudAlignment;
import com.github.astrolddd.cleanhud.config.MainHandPosition;
import com.github.astrolddd.cleanhud.config.WarningPosition;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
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
		MainHandPosition offPos = config.offhandPosition != null ? config.offhandPosition : MainHandPosition.ABOVE;
		MainHandPosition mainPos = config.mainHandPosition != null ? config.mainHandPosition : MainHandPosition.ABOVE;
		int count = 0;
		if (isOffhandVisible(config, stacks, editor) && offPos == MainHandPosition.ABOVE) {
			count++;
		}
		if (isMainhandVisible(config, stacks, editor) && mainPos == MainHandPosition.ABOVE) {
			count++;
		}
		return count;
	}

	private static boolean isOffhandVisible(ArmorHudConfig config, List<ItemStack> stacks, boolean editor) {
		ItemStack offhand = stacks.get(0);
		return config.showOffhandItem && !offhand.isEmpty();
	}

	private static boolean isMainhandVisible(ArmorHudConfig config, List<ItemStack> stacks, boolean editor) {
		ItemStack mainhand = stacks.get(1);
		return config.showMainHandItem
			&& (!config.mainHandToolsOnly || ArmorHudRenderer.isToolOrWeapon(mainhand))
			&& !mainhand.isEmpty();
	}

	static List<VanillaSlot> collectSlots(ArmorHudConfig config, List<ItemStack> stacks) {
		return collectSlots(config, stacks, true);
	}

	static List<VanillaSlot> collectSlots(ArmorHudConfig config, List<ItemStack> stacks, boolean editor) {
		if (stacks == null || stacks.size() < 6) return List.of();

		boolean offhandVisible = isOffhandVisible(config, stacks, editor);
		boolean mainhandVisible = isMainhandVisible(config, stacks, editor);
		MainHandPosition offPos = config.offhandPosition != null ? config.offhandPosition : MainHandPosition.ABOVE;
		MainHandPosition mainPos = config.mainHandPosition != null ? config.mainHandPosition : MainHandPosition.ABOVE;

		List<VanillaSlot> result = new ArrayList<>(6);

		int slotsAbove = 0;
		if (offhandVisible && offPos == MainHandPosition.ABOVE) {
			slotsAbove++;
		}
		if (mainhandVisible && mainPos == MainHandPosition.ABOVE) {
			slotsAbove++;
		}

		// Above armor: Main Hand goes over Offhand; Offhand keeps inner priority adjacent to armor.
		int aboveOffset = -slotsAbove;
		if (mainhandVisible && mainPos == MainHandPosition.ABOVE) {
			result.add(new VanillaSlot(1, EquipmentSlot.MAINHAND, stacks.get(1), SILHOUETTE_MAINHAND, aboveOffset++));
		}
		if (offhandVisible && offPos == MainHandPosition.ABOVE) {
			result.add(new VanillaSlot(0, EquipmentSlot.OFFHAND, stacks.get(0), SILHOUETTE_OFFHAND, aboveOffset++));
		}

		EquipmentSlot[] armorTypes = { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET };
		Identifier[] silhouettes = { SILHOUETTE_HELMET, SILHOUETTE_CHEST, SILHOUETTE_LEGS, SILHOUETTE_BOOTS };
		int[] order = config.reverseArmorOrder ? new int[]{ 3, 2, 1, 0 } : new int[]{ 0, 1, 2, 3 };
		int armorOffset = 0;
		for (int a : order) {
			int stackIdx = 2 + a;
			if (!ArmorHudRenderer.isArmorSlotEnabled(config, stackIdx) && !(editor && ArmorHudRenderer.allSlotsDisabled(config))) {
				continue;
			}
			ItemStack armorStack = stacks.get(stackIdx);
			result.add(new VanillaSlot(stackIdx, armorTypes[a], armorStack, silhouettes[a], armorOffset++));
		}

		// Below armor: Offhand keeps inner priority adjacent to armor; Main Hand goes below Offhand.
		int belowOffset = armorOffset;
		if (offhandVisible && offPos == MainHandPosition.BELOW) {
			result.add(new VanillaSlot(0, EquipmentSlot.OFFHAND, stacks.get(0), SILHOUETTE_OFFHAND, belowOffset++));
		}
		if (mainhandVisible && mainPos == MainHandPosition.BELOW) {
			result.add(new VanillaSlot(1, EquipmentSlot.MAINHAND, stacks.get(1), SILHOUETTE_MAINHAND, belowOffset));
		}

		return result;
	}

	static List<Integer> collectSlotIds(ArmorHudConfig config, List<ItemStack> stacks, boolean editor) {
		List<VanillaSlot> slots = collectSlots(config, stacks, editor);
		List<Integer> ids = new ArrayList<>(slots.size());
		for (VanillaSlot slot : slots) {
			ids.add(slot.slotIndex());
		}
		return ids;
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
					WarningPos wp = resolveWarningPos(config, slot.slotIndex(), slot.stack, itemX, itemY, font, editor);
					minX = Math.min(minX, wp.x() - 2);
					maxX = Math.max(maxX, wp.x() + 11);
					minY = Math.min(minY, wp.y() - 2);
					maxY = Math.max(maxY, wp.y() + 11);
				}
				String text = ArmorHudRenderer.slotReadoutText(config, slot.slotIndex(), slot.stack, editor);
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

	static void render(GuiGraphics graphics, ArmorHudConfig config, List<ItemStack> stacks, int screenWidth, int screenHeight, boolean editor) {
		if ((!editor && !config.enabled) || stacks == null || stacks.size() < 6) return;

		if (config.alignment == HudAlignment.HOTBAR_SPLIT) {
			renderHotbarSplit(graphics, config, stacks, screenWidth, screenHeight, editor);
			return;
		}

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
			drawVanillaHotbarFrame(graphics, topOffset, 0, slotCount, true);
		} else {
			drawVanillaHotbarFrame(graphics, 0, topOffset, slotCount, false);
		}

		int bob = (int) Math.round(Math.sin(System.currentTimeMillis() / 180.0) * 1.5);

		for (int i = 0; i < slotCount; i++) {
			VanillaSlot slot = slots.get(i);
			int itemX = config.alignment == HudAlignment.HORIZONTAL ? slot.offsetIndex() * SLOT_STEP + ITEM_INSET : ITEM_INSET;
			int itemY = config.alignment == HudAlignment.HORIZONTAL ? ITEM_INSET : slot.offsetIndex() * SLOT_STEP + ITEM_INSET;

			if (!slot.stack.isEmpty()) {
				ArmorHudRenderer.drawItemWithOptionalPulse(graphics, config, slot.stack, itemX, itemY, warning(config, slot.stack));
				ArmorHudRenderer.drawAmmoBadgeIfEnabled(graphics, config, slot.slotIndex(), slot.stack, itemX, itemY);
				drawDurabilityBar(graphics, config, slot.stack, itemX, itemY, editor);
				drawWarningAndText(graphics, config, slot.slotIndex(), slot.stack, itemX, itemY, bob, editor);
			} else if (slot.emptySilhouette != null) {
				graphics.blitSprite(RenderPipelines.GUI_TEXTURED, slot.emptySilhouette, itemX, itemY, ITEM_SIZE, ITEM_SIZE);
			}
		}

		pose.popMatrix();
	}

	static List<ArmorHudRenderer.SplitSlotPlacement> computeSplitPlacements(ArmorHudConfig config, List<ItemStack> stacks,
																			int screenWidth, int screenHeight, boolean editor) {
		List<Integer> leftSlots = ArmorHudRenderer.getSplitColumnSlots(config, true);
		List<Integer> rightSlots = ArmorHudRenderer.getSplitColumnSlots(config, false);
		if (leftSlots.isEmpty() && rightSlots.isEmpty()) {
			return List.of();
		}

		float scale = config.scale;
		int scaledSlotW = Math.max(1, Math.round(SLOT_SIZE * scale));
		int scaledSlotH = scaledSlotW;
		int scaledGapY = Math.round(config.spacing * scale);
		int stepY = scaledSlotH + scaledGapY;

		boolean offhandPresent = ArmorHudRenderer.isOffhandVisibleForSplit(stacks);
		boolean offhandOnLeft = ArmorHudRenderer.isOffhandOnLeft();
		int leftShift = (offhandPresent && offhandOnLeft) ? 29 : 0;
		int rightShift = (offhandPresent && !offhandOnLeft) ? 29 : 0;

		int hotbarLeft = screenWidth / 2 - 91;
		int hotbarRight = screenWidth / 2 + 91;
		int baseBottomY = screenHeight;
		int gap = Math.clamp(config.hotbarSplitGap, 0, 24);
		float textScale = config.durabilityTextScale;
		Font font = Minecraft.getInstance().font;

		List<ArmorHudRenderer.SplitSlotPlacement> placements = new ArrayList<>(leftSlots.size() + rightSlots.size());

		if (!leftSlots.isEmpty()) {
			int leftMaxTextW = maxSplitColumnTextWidth(config, stacks, leftSlots, font, textScale, editor);
			int textGap = leftMaxTextW > 0 ? 4 : 0;
			int scaledTextW = Math.round(leftMaxTextW * scale);
			int scaledTextGap = Math.round(textGap * scale);
			int leftColW = scaledSlotW + scaledTextGap + scaledTextW;
			int leftDefaultX = Math.max(2, hotbarLeft - gap - leftShift - leftColW);
			int leftTotalH = leftSlots.size() * scaledSlotH + Math.max(0, leftSlots.size() - 1) * scaledGapY;
			int leftTopY = baseBottomY - leftTotalH;
			for (int row = 0; row < leftSlots.size(); row++) {
				int idx = leftSlots.get(row);
				int defaultY = leftTopY + row * stepY;
				int x = ArmorHudRenderer.clampVisualX(leftDefaultX + config.getSplitSlotOffsetX(idx), scaledSlotW, screenWidth);
				int y = ArmorHudRenderer.clampVisualY(defaultY + config.getSplitSlotOffsetY(idx), scaledSlotH, screenHeight);
				placements.add(new ArmorHudRenderer.SplitSlotPlacement(idx, leftDefaultX, defaultY, x, y, scaledSlotW, scaledSlotH, ITEM_INSET, true, textGap));
			}
		}

		if (!rightSlots.isEmpty()) {
			int rightMaxTextW = maxSplitColumnTextWidth(config, stacks, rightSlots, font, textScale, editor);
			int textGap = rightMaxTextW > 0 ? 4 : 0;
			int scaledTextW = Math.round(rightMaxTextW * scale);
			int scaledTextGap = Math.round(textGap * scale);
			int rightColW = scaledTextW + scaledTextGap + scaledSlotW;
			int rightColX = Math.min(screenWidth - rightColW - 2, hotbarRight + gap + rightShift);
			int rightDefaultX = rightColX + scaledTextW + scaledTextGap;
			int rightTotalH = rightSlots.size() * scaledSlotH + Math.max(0, rightSlots.size() - 1) * scaledGapY;
			int rightTopY = baseBottomY - rightTotalH;
			for (int row = 0; row < rightSlots.size(); row++) {
				int idx = rightSlots.get(row);
				int defaultY = rightTopY + row * stepY;
				int x = ArmorHudRenderer.clampVisualX(rightDefaultX + config.getSplitSlotOffsetX(idx), scaledSlotW, screenWidth);
				int y = ArmorHudRenderer.clampVisualY(defaultY + config.getSplitSlotOffsetY(idx), scaledSlotH, screenHeight);
				placements.add(new ArmorHudRenderer.SplitSlotPlacement(idx, rightDefaultX, defaultY, x, y, scaledSlotW, scaledSlotH, ITEM_INSET, false, textGap));
			}
		}

		return placements;
	}

	private static int maxSplitColumnTextWidth(ArmorHudConfig config, List<ItemStack> stacks, List<Integer> slotIndices, Font font, float textScale, boolean editor) {
		if (stacks == null || stacks.isEmpty()) return 0;
		int maxW = 0;
		for (int idx : slotIndices) {
			if (idx < 0 || idx >= stacks.size()) continue;
			ItemStack st = stacks.get(idx);
			if (st == null || st.isEmpty()) continue;
			String text = ArmorHudRenderer.slotReadoutText(config, idx, st, editor);
			if (!text.isEmpty()) {
				maxW = Math.max(maxW, Math.max(1, (int) Math.ceil(font.width(text) * textScale)));
			}
		}
		return maxW;
	}

	private static Identifier emptySilhouetteForSlot(int slotIndex) {
		return switch (slotIndex) {
			case 0 -> SILHOUETTE_OFFHAND;
			case 1 -> SILHOUETTE_MAINHAND;
			case 2 -> SILHOUETTE_HELMET;
			case 3 -> SILHOUETTE_CHEST;
			case 4 -> SILHOUETTE_LEGS;
			case 5 -> SILHOUETTE_BOOTS;
			default -> null;
		};
	}

	static void renderSingleSplitSlot(GuiGraphics g, ArmorHudConfig config, List<ItemStack> stacks,
									  int slotIndex, int screenWidth, int screenHeight, boolean editor) {
		for (ArmorHudRenderer.SplitSlotPlacement p : computeSplitPlacements(config, stacks, screenWidth, screenHeight, editor)) {
			if (p.slotIndex() == slotIndex) {
				drawSingleVanillaSplitSlot(g, config, stacks, p, editor);
				return;
			}
		}
	}

	private static void renderHotbarSplit(GuiGraphics g, ArmorHudConfig config, List<ItemStack> stacks, int screenWidth, int screenHeight, boolean editor) {
		List<ArmorHudRenderer.SplitSlotPlacement> placements = computeSplitPlacements(config, stacks, screenWidth, screenHeight, editor);
		for (ArmorHudRenderer.SplitSlotPlacement p : placements) {
			drawSingleVanillaSplitSlot(g, config, stacks, p, editor);
		}
	}

	private static void drawSingleVanillaSplitSlot(GuiGraphics g, ArmorHudConfig config, List<ItemStack> stacks,
												   ArmorHudRenderer.SplitSlotPlacement p, boolean editor) {
		int idx = p.slotIndex();
		if (stacks == null || idx < 0 || idx >= stacks.size()) return;
		ItemStack st = stacks.get(idx);
		if (idx == 0 && !isOffhandVisible(config, stacks, editor)) return;
		if (idx == 1 && !isMainhandVisible(config, stacks, editor)) return;
		if (idx >= 2) {
			if (!ArmorHudRenderer.isArmorSlotEnabled(config, idx) && !(editor && ArmorHudRenderer.allSlotsDisabled(config))) return;
		}

		int bob = (int) Math.round(Math.sin(System.currentTimeMillis() / 180.0) * 1.5);
		int textGap = p.textGap() > 0 ? p.textGap() : 4;
		float textScale = config.durabilityTextScale;
		int textHeight = Math.max(1, (int) Math.ceil(8 * textScale));
		Font font = Minecraft.getInstance().font;

		var pose = g.pose();
		pose.pushMatrix();
		pose.translate(p.x(), p.y());
		pose.scale(config.scale, config.scale);

		drawVanillaHotbarFrame(g, 0, 0, 1, false);
		int itemX = p.iconLocalX();
		int itemY = ITEM_INSET;

		if (st != null && !st.isEmpty()) {
			boolean warn = warning(config, st);
			ArmorHudRenderer.drawItemWithOptionalPulse(g, config, st, itemX, itemY, warn);
			ArmorHudRenderer.drawAmmoBadgeIfEnabled(g, config, idx, st, itemX, itemY);
			drawDurabilityBar(g, config, st, itemX, itemY, editor);

			String text = ArmorHudRenderer.slotReadoutText(config, idx, st, editor);
			if (!text.isEmpty()) {
				int color = ArmorHudRenderer.slotReadoutColor(config, idx, st);
				int textWidth = Math.max(1, (int) Math.ceil(font.width(text) * textScale));
				int textX = p.iconOnLeft() ? (SLOT_SIZE + textGap) : (-textGap - textWidth);
				int textY = itemY + Math.round((ITEM_SIZE - textHeight) / 2f);
				drawScaledString(g, font, text, textX, textY, textScale, color);
			}
			if (warn) {
				int warnX = p.iconOnLeft() ? (-12 + bob) : (SLOT_SIZE + 2 + bob);
				int warnY = itemY + (ITEM_SIZE - 10) / 2;
				ArmorHudRenderer.drawWarningMarker(g, warnX, warnY, config, false);
			}
		} else {
			Identifier sil = emptySilhouetteForSlot(idx);
			if (sil != null) {
				g.blitSprite(RenderPipelines.GUI_TEXTURED, sil, itemX, itemY, ITEM_SIZE, ITEM_SIZE);
			}
		}

		pose.popMatrix();
	}

	private static void drawVanillaHotbarFrame(GuiGraphics g, int x, int y, int slotCount, boolean horizontal) {
		int clampedSlots = Math.clamp(slotCount, 1, 9);
		int totalLength = measureLength(clampedSlots);

		if (horizontal || clampedSlots == 1) {
			g.blitSprite(RenderPipelines.GUI_TEXTURED, HOTBAR_SPRITE, 182, 22, 0, 0, x, y, totalLength - 3, SLOT_SIZE);
			g.blitSprite(RenderPipelines.GUI_TEXTURED, HOTBAR_SPRITE, 182, 22, 179, 0, x + totalLength - 3, y, 3, SLOT_SIZE);
		} else {
			var pose = g.pose();
			pose.pushMatrix();
			pose.translate(x + SLOT_SIZE, y);
			pose.rotate((float) Math.toRadians(90));
			g.blitSprite(RenderPipelines.GUI_TEXTURED, HOTBAR_SPRITE, 182, 22, 0, 0, 0, 0, totalLength - 3, SLOT_SIZE);
			g.blitSprite(RenderPipelines.GUI_TEXTURED, HOTBAR_SPRITE, 182, 22, 179, 0, totalLength - 3, 0, 3, SLOT_SIZE);
			pose.popMatrix();
		}
	}

	private static void drawDurabilityBar(GuiGraphics g, ArmorHudConfig config, ItemStack stack, int itemX, int itemY, boolean editor) {
		if (!ArmorHudRenderer.shouldShowDurabilityBar(config, stack, editor)) return;
		float fraction = durability(stack);
		int barX = itemX + 2;
		int barY = itemY + 13;
		int fillWidth = Math.max(1, Math.round(12 * fraction));

		g.fill(barX, barY, barX + 12, barY + 2, 0xFF000000);
		g.fill(barX, barY, barX + fillWidth, barY + 1, ArmorHudRenderer.resolveDurabilityColor(config, fraction));
	}

	private static void drawWarningAndText(GuiGraphics g, ArmorHudConfig config, int slotIndex, ItemStack stack, int itemX, int itemY, int bob, boolean editor) {
		Font font = Minecraft.getInstance().font;

		if (warning(config, stack)) {
			WarningPos wp = resolveWarningPos(config, slotIndex, stack, itemX, itemY, font, editor);
			int warnX = wp.x() + (wp.verticalBob() ? 0 : bob);
			int warnY = wp.y() + (wp.verticalBob() ? bob : 0);
			ArmorHudRenderer.drawWarningMarker(g, warnX, warnY, config, false);
		}

		String text = ArmorHudRenderer.slotReadoutText(config, slotIndex, stack, editor);
		if (!text.isEmpty()) {
			int color = ArmorHudRenderer.slotReadoutColor(config, slotIndex, stack);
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

	private static void drawScaledString(GuiGraphics g, Font font, String text, int x, int y, float scale, int color) {
		var pose = g.pose();
		pose.pushMatrix();
		pose.translate(x, y);
		pose.scale(scale, scale);
		g.drawString(font, text, 0, 0, color, true);
		pose.popMatrix();
	}

	private static WarningPos resolveWarningPos(ArmorHudConfig config, int slotIndex, ItemStack stack, int itemX, int itemY, Font font, boolean editor) {
		String durText = ArmorHudRenderer.slotReadoutText(config, slotIndex, stack, editor);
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
