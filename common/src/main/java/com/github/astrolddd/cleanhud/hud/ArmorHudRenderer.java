package com.github.astrolddd.cleanhud.hud;

import com.github.astrolddd.cleanhud.config.ArmorHudConfig;
import com.github.astrolddd.cleanhud.config.DurabilityMode;
import com.github.astrolddd.cleanhud.config.DurabilityTextPosition;
import com.github.astrolddd.cleanhud.config.HotbarSplitMode;
import com.github.astrolddd.cleanhud.config.HudAlignment;
import com.github.astrolddd.cleanhud.config.MainHandPosition;
import com.github.astrolddd.cleanhud.config.WarningPosition;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.FireworkRocketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

public final class ArmorHudRenderer {
	public record HudBounds(int x, int y, int width, int height, int offsetX, int offsetY) {
	}
	record LocalBounds(int offsetX, int offsetY, int width, int height) {
	}
	public static final int MIN_VISIBLE_PX = 16;
	private static final int BAR_OFFSET_Y = 15;
	private static final int BAR_HEIGHT_SPACE = 2;

	private static final EquipmentSlot[] ARMOR_SLOTS = {
		EquipmentSlot.HEAD,
		EquipmentSlot.CHEST,
		EquipmentSlot.LEGS,
		EquipmentSlot.FEET
	};

	private static final Set<EquipmentSlot> WARNED_ARMOR = EnumSet.noneOf(EquipmentSlot.class);
	private static boolean warnedOffhand = false;
	private static boolean warnedMainhand = false;

	private ArmorHudRenderer() {
	}

	private record BarRender(int x, int y, float durability) {
	}

	private record WarningRender(int x, int y) {
	}

	public record AmmoInfo(String text, int color, ItemStack nextAmmo) {
	}

	public record SplitSlotPlacement(int slotIndex, int defaultX, int defaultY, int x, int y,
									 int width, int height, int iconLocalX, boolean iconOnLeft, int textGap) {
	}

	private static List<ItemStack> testInventoryOverride = null;
	private static Boolean testOffhandOnLeftOverride = null;

	public static void setTestInventoryOverride(List<ItemStack> items) {
		testInventoryOverride = items;
	}

	public static void setTestOffhandSideOverride(Boolean offhandOnLeft) {
		testOffhandOnLeftOverride = offhandOnLeft;
	}

	public static void clearTestOverrides() {
		testInventoryOverride = null;
		testOffhandOnLeftOverride = null;
	}

	public static boolean isOffhandOnLeft() {
		if (testOffhandOnLeftOverride != null) {
			return testOffhandOnLeftOverride;
		}
		Minecraft client = Minecraft.getInstance();
		Player player = client != null ? client.player : null;
		return player == null || player.getMainArm() == HumanoidArm.RIGHT;
	}

	static boolean isOffhandVisibleForSplit(List<ItemStack> armorStacks) {
		if (armorStacks != null && !armorStacks.isEmpty() && !armorStacks.get(0).isEmpty()) {
			return true;
		}
		Minecraft client = Minecraft.getInstance();
		return client != null && client.player != null && !client.player.getOffhandItem().isEmpty();
	}

	public static void drawHotbarReference(GuiGraphicsExtractor g, int screenWidth, int screenHeight, boolean offhandVisible, boolean offhandOnLeft) {
		int hotbarLeft = screenWidth / 2 - 91;
		int hotbarTop = screenHeight - 22;
		g.fill(hotbarLeft, hotbarTop, hotbarLeft + 182, hotbarTop + 22, 0x55222630);
		g.fill(hotbarLeft, hotbarTop, hotbarLeft + 182, hotbarTop + 1, 0x887A869A);
		g.fill(hotbarLeft, hotbarTop + 21, hotbarLeft + 182, hotbarTop + 22, 0x887A869A);
		g.fill(hotbarLeft, hotbarTop, hotbarLeft + 1, hotbarTop + 22, 0x887A869A);
		g.fill(hotbarLeft + 181, hotbarTop, hotbarLeft + 182, hotbarTop + 22, 0x887A869A);
		Font font = Minecraft.getInstance().font;
		g.centeredText(font, "HOTBAR", screenWidth / 2, hotbarTop + 7, 0xAA9FB4D8);
		if (offhandVisible) {
			int ox = offhandOnLeft ? (hotbarLeft - 29) : (hotbarLeft + 182 + 7);
			g.fill(ox, hotbarTop, ox + 22, hotbarTop + 22, 0x55222630);
			g.fill(ox, hotbarTop, ox + 22, hotbarTop + 1, 0x88E5B84B);
			g.fill(ox, hotbarTop + 21, ox + 22, hotbarTop + 22, 0x88E5B84B);
			g.fill(ox, hotbarTop, ox + 1, hotbarTop + 22, 0x88E5B84B);
			g.fill(ox + 21, hotbarTop, ox + 22, hotbarTop + 22, 0x88E5B84B);
			g.centeredText(font, "OH", ox + 11, hotbarTop + 7, 0xCCE5B84B);
		}
	}

	private static boolean hasInfinityEnchantment(ItemStack stack) {
		if (stack == null || stack.isEmpty()) return false;
		ItemEnchantments ench = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
		for (var entry : ench.entrySet()) {
			var keyOpt = entry.getKey().unwrapKey();
			if (keyOpt.isPresent() && "infinity".equals(keyOpt.get().identifier().getPath()) && entry.getIntValue() > 0) {
				return true;
			}
		}
		return false;
	}

	public static boolean isRangedAmmoWeapon(ItemStack stack) {
		if (stack == null || stack.isEmpty()) return false;
		return stack.getItem() instanceof BowItem || stack.getItem() instanceof CrossbowItem;
	}

	public static AmmoInfo resolveAmmoInfo(ArmorHudConfig config, ItemStack weapon) {
		if (config == null || !config.showBowArrowCount || !isRangedAmmoWeapon(weapon)) {
			return null;
		}
		boolean isCrossbow = weapon.getItem() instanceof CrossbowItem;
		int arrowCount = 0;
		int regularArrows = 0;
		int fireworkCount = 0;
		ItemStack nextAmmo = ItemStack.EMPTY;

		if (isCrossbow && CrossbowItem.isCharged(weapon)) {
			ChargedProjectiles charged = weapon.get(DataComponents.CHARGED_PROJECTILES);
			if (charged != null && !charged.isEmpty()) {
				nextAmmo = com.github.astrolddd.cleanhud.VersionBridge.firstChargedProjectile(charged);
			}
		}

		List<ItemStack> scanList = testInventoryOverride;
		Player player = null;
		if (scanList == null) {
			Minecraft client = Minecraft.getInstance();
			player = client != null ? client.player : null;
			if (player != null) {
				var inv = player.getInventory();
				int size = inv.getContainerSize();
				for (int i = 0; i < size; i++) {
					ItemStack s = inv.getItem(i);
					if (s.isEmpty()) continue;
					if (s.getItem() instanceof ArrowItem) {
						arrowCount += s.getCount();
						if (s.is(Items.ARROW)) regularArrows += s.getCount();
						if (nextAmmo.isEmpty()) nextAmmo = s;
					} else if (isCrossbow && s.getItem() instanceof FireworkRocketItem) {
						fireworkCount += s.getCount();
						if (nextAmmo.isEmpty()) nextAmmo = s;
					}
				}
				if (nextAmmo.isEmpty()) {
					ItemStack vanillaProj = player.getProjectile(weapon);
					if (vanillaProj != null && !vanillaProj.isEmpty()) {
						nextAmmo = vanillaProj;
					}
				}
			}
		} else {
			for (ItemStack s : scanList) {
				if (s == null || s.isEmpty()) continue;
				if (s.getItem() instanceof ArrowItem) {
					arrowCount += s.getCount();
					if (s.is(Items.ARROW)) regularArrows += s.getCount();
					if (nextAmmo.isEmpty()) nextAmmo = s;
				} else if (isCrossbow && s.getItem() instanceof FireworkRocketItem) {
					fireworkCount += s.getCount();
					if (nextAmmo.isEmpty()) nextAmmo = s;
				}
			}
		}

		int total = isCrossbow ? (arrowCount + fireworkCount) : arrowCount;
		boolean infinite = !isCrossbow && hasInfinityEnchantment(weapon) && regularArrows > 0;
		if (infinite) {
			return new AmmoInfo("\u221E", 0xFFFFFFFF, nextAmmo.isEmpty() ? new ItemStack(Items.ARROW) : nextAmmo);
		}
		if (total <= 0) {
			return new AmmoInfo("0", 0xFFFF3B3B, ItemStack.EMPTY);
		}
		return new AmmoInfo(String.valueOf(total), 0xFFFFFFFF, nextAmmo);
	}

	public static int countTotalTotems(ItemStack stack) {
		if (stack == null || !stack.is(Items.TOTEM_OF_UNDYING)) return 0;
		List<ItemStack> scanList = testInventoryOverride;
		if (scanList != null) {
			int total = 0;
			for (ItemStack s : scanList) {
				if (s != null && s.is(Items.TOTEM_OF_UNDYING)) {
					total += s.getCount();
				}
			}
			return total > 0 ? total : Math.max(1, stack.getCount());
		}
		Minecraft client = Minecraft.getInstance();
		Player player = client != null ? client.player : null;
		if (player == null) {
			return Math.max(1, stack.getCount());
		}
		var inv = player.getInventory();
		int size = inv.getContainerSize();
		int total = 0;
		for (int i = 0; i < size; i++) {
			ItemStack s = inv.getItem(i);
			if (!s.isEmpty() && s.is(Items.TOTEM_OF_UNDYING)) {
				total += s.getCount();
			}
		}
		return total > 0 ? total : Math.max(1, stack.getCount());
	}

	static void drawAmmoBadgeIfEnabled(GuiGraphicsExtractor g, ArmorHudConfig config, int slotIndex, ItemStack stack, int itemX, int itemY) {
		if (config == null || !config.showBowAmmoIcon || (slotIndex != 0 && slotIndex != 1)) return;
		AmmoInfo info = resolveAmmoInfo(config, stack);
		if (info == null || info.nextAmmo() == null || info.nextAmmo().isEmpty()) return;
		var pose = g.pose();
		pose.pushMatrix();
		pose.translate(itemX + 8.5f, itemY + 7.5f);
		pose.scale(0.55f, 0.55f);
		g.item(info.nextAmmo(), 0, 0);
		pose.popMatrix();
	}

	public static List<ItemStack> collectArmorStacks(Player player) {
		List<ItemStack> stacks = new ArrayList<>(6);
		stacks.add(player.getOffhandItem());
		stacks.add(player.getMainHandItem());
		for (EquipmentSlot slot : ARMOR_SLOTS) {
			stacks.add(player.getItemBySlot(slot));
		}
		return stacks;
	}

	public static int countEquipped(List<ItemStack> armorStacks) {
		int count = 0;
		for (ItemStack stack : armorStacks) {
			if (!stack.isEmpty()) {
				count++;
			}
		}
		return count;
	}

	public static int measureWidth(ArmorHudConfig config, List<ItemStack> armorStacks) {
		return measureWidth(config, armorStacks, true);
	}

	public static int measureWidth(ArmorHudConfig config, List<ItemStack> armorStacks, boolean editor) {
		if (config.isVanillaStyle()) {
			return VanillaHotbarRenderer.measureWidth(config, armorStacks, editor);
		}
		if (!hasVisibleStack(config, armorStacks, editor)) {
			return 0;
		}
		int slotWidth = slotWidth(config, armorStacks, editor);
		if (config.alignment == HudAlignment.HORIZONTAL) {
			int slots = horizontalLayoutSlots(config, armorStacks, editor);
			return slotWidth * slots + config.spacing * (slots - 1);
		}
		return slotWidth;
	}

	public static int measureHeight(ArmorHudConfig config, List<ItemStack> armorStacks) {
		return measureHeight(config, armorStacks, true);
	}

	static int measureHeight(ArmorHudConfig config, List<ItemStack> armorStacks, boolean editor) {
		if (config.isVanillaStyle()) {
			return VanillaHotbarRenderer.measureHeight(config, armorStacks, editor);
		}
		if (!hasVisibleStack(config, armorStacks, editor)) {
			return 0;
		}
		int slotHeight = slotHeight(config, armorStacks, editor);
		if (config.alignment == HudAlignment.VERTICAL) {
			int slots = verticalLayoutSlots(config, armorStacks, editor);
			return slotHeight * slots + config.spacing * (slots - 1);
		}
		return slotHeight;
	}

	public static int measureVisualWidth(ArmorHudConfig config, List<ItemStack> armorStacks) {
		return measureVisualWidth(config, armorStacks, true);
	}

	static int measureVisualWidth(ArmorHudConfig config, List<ItemStack> armorStacks, boolean editor) {
		if (config.isVanillaStyle()) {
			return VanillaHotbarRenderer.measureVisualWidth(config, armorStacks, editor);
		}
		return rotatedWidth(config, measureWidth(config, armorStacks, editor), measureHeight(config, armorStacks, editor));
	}

	public static int measureVisualHeight(ArmorHudConfig config, List<ItemStack> armorStacks) {
		return measureVisualHeight(config, armorStacks, true);
	}

	static int measureVisualHeight(ArmorHudConfig config, List<ItemStack> armorStacks, boolean editor) {
		if (config.isVanillaStyle()) {
			return VanillaHotbarRenderer.measureVisualHeight(config, armorStacks, editor);
		}
		return rotatedHeight(config, measureWidth(config, armorStacks, editor), measureHeight(config, armorStacks, editor));
	}

	static int rotatedWidth(ArmorHudConfig config, int width, int height) {
		double radians = Math.toRadians(config.rotation);
		double scaledWidth = width * config.scale;
		double scaledHeight = height * config.scale;
		return Math.max(1, (int) Math.ceil(Math.abs(scaledWidth * Math.cos(radians)) + Math.abs(scaledHeight * Math.sin(radians))));
	}

	static int rotatedHeight(ArmorHudConfig config, int width, int height) {
		double radians = Math.toRadians(config.rotation);
		double scaledWidth = width * config.scale;
		double scaledHeight = height * config.scale;
		return Math.max(1, (int) Math.ceil(Math.abs(scaledWidth * Math.sin(radians)) + Math.abs(scaledHeight * Math.cos(radians))));
	}

	static LocalBounds computeRotatedBounds(double minX, double minY, double maxX, double maxY,
											double pivotX, double pivotY, ArmorHudConfig config, boolean floorUnrotated) {
		int relLeft;
		int relTop;
		int relRight;
		int relBottom;
		if (config.rotation == 0.0f) {
			if (floorUnrotated) {
				relLeft = (int) Math.floor(minX * config.scale);
				relTop = (int) Math.floor(minY * config.scale);
				relRight = (int) Math.ceil(maxX * config.scale);
				relBottom = (int) Math.ceil(maxY * config.scale);
			} else {
				relLeft = Math.round((float) minX * config.scale);
				relTop = Math.round((float) minY * config.scale);
				relRight = Math.round((float) maxX * config.scale);
				relBottom = Math.round((float) maxY * config.scale);
			}
		} else {
			double rad = Math.toRadians(config.rotation);
			double cos = Math.cos(rad);
			double sin = Math.sin(rad);
			double[] xs = {minX, maxX, minX, maxX};
			double[] ys = {minY, minY, maxY, maxY};
			double rMinX = Double.POSITIVE_INFINITY;
			double rMinY = Double.POSITIVE_INFINITY;
			double rMaxX = Double.NEGATIVE_INFINITY;
			double rMaxY = Double.NEGATIVE_INFINITY;
			for (int k = 0; k < 4; k++) {
				double dx = xs[k] - pivotX;
				double dy = ys[k] - pivotY;
				double rx = pivotX + dx * cos - dy * sin;
				double ry = pivotY + dx * sin + dy * cos;
				rMinX = Math.min(rMinX, rx);
				rMinY = Math.min(rMinY, ry);
				rMaxX = Math.max(rMaxX, rx);
				rMaxY = Math.max(rMaxY, ry);
			}
			relLeft = (int) Math.floor(rMinX * config.scale);
			relTop = (int) Math.floor(rMinY * config.scale);
			relRight = (int) Math.ceil(rMaxX * config.scale);
			relBottom = (int) Math.ceil(rMaxY * config.scale);
		}
		return new LocalBounds(
			relLeft,
			relTop,
			Math.max(1, relRight - relLeft),
			Math.max(1, relBottom - relTop)
		);
	}

	public static int clampVisualX(int visualX, int visualWidth, int screenWidth) {
		int minVisible = Math.min(MIN_VISIBLE_PX, Math.max(1, visualWidth));
		int minX = minVisible - visualWidth;
		int maxX = screenWidth - minVisible;
		return clamp(visualX, minX, Math.max(minX, maxX));
	}

	public static int clampVisualY(int visualY, int visualHeight, int screenHeight) {
		int minVisible = Math.min(MIN_VISIBLE_PX, Math.max(1, visualHeight));
		int minY = minVisible - visualHeight;
		int maxY = screenHeight - minVisible;
		return clamp(visualY, minY, Math.max(minY, maxY));
	}

	private static LocalBounds measureLocalBounds(ArmorHudConfig config, List<ItemStack> armorStacks, boolean editor) {
		if (armorStacks == null || armorStacks.isEmpty() || countVisible(config, armorStacks, editor) == 0) {
			return new LocalBounds(
				0,
				0,
				Math.max(1, measureVisualWidth(config, armorStacks, editor)),
				Math.max(1, measureVisualHeight(config, armorStacks, editor))
			);
		}

		Font font = Minecraft.getInstance().font;
		int slotW = slotWidth(config, armorStacks, editor);
		int strideX = slotW + config.spacing;
		int strideY = slotHeight(config, armorStacks, editor) + config.spacing;
		int maxTextWidth = maxDurabilityTextWidth(config, armorStacks, editor);
		int minX = Integer.MAX_VALUE;
		int minY = Integer.MAX_VALUE;
		int maxX = Integer.MIN_VALUE;
		int maxY = Integer.MIN_VALUE;
		for (int i = 0; i < armorStacks.size(); i++) {
			ItemStack stack = armorStacks.get(i);
			if (!shouldRenderStack(config, armorStacks, i, stack, editor)) {
				continue;
			}
			int slotX = config.alignment == HudAlignment.HORIZONTAL ? horizontalSlotX(config, armorStacks, i, strideX, editor) : 0;
			int slotY = config.alignment == HudAlignment.VERTICAL ? verticalSlotY(config, armorStacks, i, strideY, editor) : 0;
			int padding = config.padding;
			String text = slotReadoutText(config, i, stack, editor);
			int itemX = computeItemX(config, slotX, padding, slotW, maxTextWidth);
			int itemY = slotY + padding;

			minX = Math.min(minX, itemX);
			minY = Math.min(minY, itemY);
			maxX = Math.max(maxX, itemX + 16);
			maxY = Math.max(maxY, itemY + (config.showBackground ? itemBackgroundHeight(config, stack, editor) : 16));

			if (shouldShowDurabilityBar(config, stack, editor)) {
				int barX = barX(itemX);
				int barY = itemY + barOffsetY(config, i);
				minX = Math.min(minX, barX);
				minY = Math.min(minY, barY);
				maxX = Math.max(maxX, barX + barWidth());
				maxY = Math.max(maxY, barY + 2);
			}

			if (!text.isEmpty()) {
				float textScale = textRenderScale(config);
				int textWidth = scaledTextWidth(font, text, textScale);
				int textX = computeTextX(config, slotX, padding, itemX, maxTextWidth, textWidth);
				int textY = config.durabilityTextPosition == DurabilityTextPosition.BELOW
					? itemY + 16 + padding + 4
					: itemY + (16 - textHeight(config)) / 2;
				minX = Math.min(minX, textX);
				minY = Math.min(minY, textY);
				maxX = Math.max(maxX, textX + textWidth);
				maxY = Math.max(maxY, textY + textHeight(config));
			}

			if (isWarningStack(config, stack)) {
				WarningRender wr = resolveWarningPos(config, stack, slotX, slotY, itemX, itemY, text, maxTextWidth, font, editor);
				minX = Math.min(minX, wr.x());
				minY = Math.min(minY, wr.y());
				maxX = Math.max(maxX, wr.x() + 9);
				maxY = Math.max(maxY, wr.y() + 9);
			}
		}

		if (minX == Integer.MAX_VALUE) {
			return new LocalBounds(
				0,
				0,
				Math.max(1, measureVisualWidth(config, armorStacks, editor)),
				Math.max(1, measureVisualHeight(config, armorStacks, editor))
			);
		}

		double pivotX = measureWidth(config, armorStacks, editor) / 2.0;
		double pivotY = measureHeight(config, armorStacks, editor) / 2.0;
		return computeRotatedBounds(minX, minY, maxX, maxY, pivotX, pivotY, config, false);
	}

	public static HudBounds visualBounds(ArmorHudConfig config, List<ItemStack> armorStacks, int screenWidth, int screenHeight) {
		return visualBounds(config, armorStacks, screenWidth, screenHeight, true);
	}

	static HudBounds visualBounds(ArmorHudConfig config, List<ItemStack> armorStacks, int screenWidth, int screenHeight, boolean editor) {
		if (config.alignment == HudAlignment.HOTBAR_SPLIT) {
			List<SplitSlotPlacement> placements = computeSplitPlacements(config, armorStacks, screenWidth, screenHeight, editor);
			if (!placements.isEmpty()) {
				int minX = Integer.MAX_VALUE;
				int minY = Integer.MAX_VALUE;
				int maxX = Integer.MIN_VALUE;
				int maxY = Integer.MIN_VALUE;
				for (SplitSlotPlacement p : placements) {
					minX = Math.min(minX, p.x());
					minY = Math.min(minY, p.y());
					maxX = Math.max(maxX, p.x() + p.width());
					maxY = Math.max(maxY, p.y() + p.height());
				}
				return new HudBounds(minX, minY, Math.max(1, maxX - minX), Math.max(1, maxY - minY), 0, 0);
			}
		}
		if (config.isVanillaStyle()) {
			return VanillaHotbarRenderer.visualBounds(config, armorStacks, screenWidth, screenHeight, editor);
		}
		return buildHudBounds(config, measureLocalBounds(config, armorStacks, editor), screenWidth, screenHeight);
	}

	static HudBounds buildHudBounds(ArmorHudConfig config, LocalBounds local, int screenWidth, int screenHeight) {
		int originX = clampOriginX(config, local, screenWidth);
		int originY = clampOriginY(config, local, screenHeight);
		return new HudBounds(
			originX + local.offsetX(),
			originY + local.offsetY(),
			local.width(),
			local.height(),
			local.offsetX(),
			local.offsetY()
		);
	}

	static int clampOriginX(ArmorHudConfig config, LocalBounds local, int screenWidth) {
		int rawX = config.resolveX(screenWidth);
		return clampVisualX(rawX + local.offsetX(), local.width(), screenWidth) - local.offsetX();
	}

	static int clampOriginY(ArmorHudConfig config, LocalBounds local, int screenHeight) {
		int rawY = config.resolveY(screenHeight);
		return clampVisualY(rawY + local.offsetY(), local.height(), screenHeight) - local.offsetY();
	}

	public static int visualX(ArmorHudConfig config, List<ItemStack> armorStacks, int screenWidth) {
		if (config.isVanillaStyle()) {
			return VanillaHotbarRenderer.renderX(config, armorStacks, screenWidth, true);
		}
		return renderX(config, armorStacks, screenWidth, true);
	}

	public static int visualY(ArmorHudConfig config, List<ItemStack> armorStacks, int screenHeight) {
		if (config.isVanillaStyle()) {
			return VanillaHotbarRenderer.renderY(config, armorStacks, screenHeight, true);
		}
		return renderY(config, armorStacks, screenHeight, true);
	}

	private static int slotHeight(ArmorHudConfig config, List<ItemStack> armorStacks, boolean editor) {
		int height = 16 + config.padding * 2;
		if (config.showDurabilityBar) {
			height += BAR_HEIGHT_SPACE;
		}
		int maxTextW = maxDurabilityTextWidth(config, armorStacks, editor);
		if (maxTextW > 0 && config.durabilityTextPosition == DurabilityTextPosition.BELOW) {
			height += textHeight(config) + 4;
		}
		return height;
	}

	private static int slotWidth(ArmorHudConfig config, List<ItemStack> armorStacks, boolean editor) {
		int width = 16 + config.padding * 2;
		int maxTextW = maxDurabilityTextWidth(config, armorStacks, editor);
		if (maxTextW > 0 && config.durabilityTextPosition != DurabilityTextPosition.BELOW) {
			width += 4 + maxTextW;
		} else if (config.alignment == HudAlignment.HORIZONTAL && config.durabilityTextPosition == DurabilityTextPosition.BELOW) {
			int renderedMaxW = maxRenderedReadoutWidth(config, armorStacks, editor);
			if (renderedMaxW > width) {
				width = renderedMaxW;
			}
		}
		return width;
	}

	private static int computeItemX(ArmorHudConfig config, int slotX, int padding, int slotW, int maxTextWidth) {
		int itemX = slotX + padding;
		if (maxTextWidth > 0 && config.durabilityTextPosition == DurabilityTextPosition.LEFT) {
			itemX += maxTextWidth + 4;
		} else if (config.alignment == HudAlignment.HORIZONTAL && config.durabilityTextPosition == DurabilityTextPosition.BELOW) {
			itemX += Math.max(0, (slotW - (16 + padding * 2)) / 2);
		}
		return itemX;
	}

	private static int computeTextX(ArmorHudConfig config, int slotX, int padding, int itemX, int maxTextWidth, int textWidth) {
		return switch (config.durabilityTextPosition) {
			case LEFT -> slotX + padding + maxTextWidth - textWidth;
			case RIGHT -> itemX + 16 + 4;
			case BELOW -> itemX + (16 - textWidth) / 2;
		};
	}

	private static int maxRenderedReadoutWidth(ArmorHudConfig config, List<ItemStack> armorStacks, boolean editor) {
		if (armorStacks == null || armorStacks.isEmpty()) {
			return 0;
		}
		Font font = Minecraft.getInstance().font;
		float scale = textRenderScale(config);
		int maxWidth = 0;
		for (int i = 0; i < armorStacks.size(); i++) {
			ItemStack stack = armorStacks.get(i);
			if (!shouldRenderStack(config, armorStacks, i, stack, editor)) {
				continue;
			}
			String readout = slotReadoutText(config, i, stack, editor);
			if (!readout.isEmpty()) {
				maxWidth = Math.max(maxWidth, scaledTextWidth(font, readout, scale));
			}
		}
		return maxWidth;
	}

	private static int maxDurabilityTextWidth(ArmorHudConfig config, List<ItemStack> armorStacks, boolean editor) {
		Font font = Minecraft.getInstance().font;
		float scale = textRenderScale(config);
		int maxWidth = 0;
		if (config.durabilityMode == DurabilityMode.PERCENTAGE) {
			maxWidth = scaledTextWidth(font, "100%", scale);
		} else if (config.durabilityMode == DurabilityMode.NUMERIC) {
			maxWidth = scaledTextWidth(font, "9999", scale);
		} else if (config.durabilityMode == DurabilityMode.CURRENT_MAX) {
			maxWidth = scaledTextWidth(font, "999/999", scale);
		}
		if (armorStacks != null) {
			for (int i = 0; i < armorStacks.size(); i++) {
				ItemStack stack = armorStacks.get(i);
				if (!shouldRenderStack(config, armorStacks, i, stack, editor)) {
					continue;
				}
				String readout = slotReadoutText(config, i, stack, editor);
				if (!readout.isEmpty()) {
					maxWidth = Math.max(maxWidth, scaledTextWidth(font, readout, scale));
				}
			}
		}
		return maxWidth;
	}

	private static float textRenderScale(ArmorHudConfig config) {
		return Math.max(0.25f, config.durabilityTextScale);
	}

	private static int scaledTextWidth(Font font, String text, float scale) {
		return Math.max(1, (int) Math.ceil(font.width(text) * scale));
	}

	private static int textHeight(ArmorHudConfig config) {
		return Math.max(1, (int) Math.ceil(8 * textRenderScale(config)));
	}

	public static void render(GuiGraphicsExtractor graphics, ArmorHudConfig config, List<ItemStack> armorStacks, int screenWidth, int screenHeight) {
		renderWithMode(graphics, config, armorStacks, screenWidth, screenHeight, false);
	}

	public static void renderEditor(GuiGraphicsExtractor graphics, ArmorHudConfig config, List<ItemStack> armorStacks, int screenWidth, int screenHeight) {
		renderWithMode(graphics, config, armorStacks, screenWidth, screenHeight, true);
	}

	private static void renderWithMode(GuiGraphicsExtractor graphics, ArmorHudConfig config, List<ItemStack> armorStacks, int screenWidth, int screenHeight, boolean editor) {
		if (config == null || (!editor && !config.enabled) || armorStacks == null || armorStacks.isEmpty()) {
			return;
		}
		if (!editor) {
			checkAndPlayWarningSounds(config, armorStacks);
		}
		if (config.isVanillaStyle()) {
			VanillaHotbarRenderer.render(graphics, config, armorStacks, screenWidth, screenHeight, editor);
			return;
		}
		if (countVisible(config, armorStacks, editor) == 0) {
			return;
		}
		if (config.alignment == HudAlignment.HOTBAR_SPLIT) {
			renderHotbarSplit(graphics, config, armorStacks, screenWidth, screenHeight, editor);
			return;
		}
		int hudWidth = measureWidth(config, armorStacks, editor);
		int hudHeight = measureHeight(config, armorStacks, editor);
		int x = renderX(config, armorStacks, screenWidth, editor);
		int y = renderY(config, armorStacks, screenHeight, editor);
		renderTransformed(graphics, config, armorStacks, x, y, hudWidth, hudHeight, editor);
	}

	private static void checkAndPlayWarningSounds(ArmorHudConfig config, List<ItemStack> armorStacks) {
		if (!config.durabilityWarning || !config.playBreakSound || armorStacks.size() < 6) {
			return;
		}
		Minecraft client = Minecraft.getInstance();
		if (client == null || client.player == null || client.isPaused()) return;

		for (int i = 0; i < armorStacks.size(); i++) {
			ItemStack stack = armorStacks.get(i);
			boolean isWarning = isWarningStack(config, stack);

			if (i == 0) {
				if (isWarning && !warnedOffhand) {
					warnedOffhand = true;
					playWarningSound(client);
				} else if (!isWarning) {
					warnedOffhand = false;
				}
			} else if (i == 1) {
				if (isWarning && !warnedMainhand) {
					warnedMainhand = true;
					playWarningSound(client);
				} else if (!isWarning) {
					warnedMainhand = false;
				}
			} else {
				EquipmentSlot slot = ARMOR_SLOTS[i - 2];
				if (isWarning && !WARNED_ARMOR.contains(slot)) {
					WARNED_ARMOR.add(slot);
					playWarningSound(client);
				} else if (!isWarning) {
					WARNED_ARMOR.remove(slot);
				}
			}
		}
	}

	public static void triggerWarningSoundBurst(int count, float intervalSeconds) {
		com.github.astrolddd.cleanhud.CleanHudClient.triggerWarningSoundBurst(count, intervalSeconds);
	}

	private static void playWarningSound(Minecraft client) {
		ArmorHudConfig config = com.github.astrolddd.cleanhud.config.ConfigManager.get();
		com.github.astrolddd.cleanhud.CleanHudClient.triggerWarningSoundBurst(config.breakSoundCount, config.breakSoundInterval);
	}

	private static int renderX(ArmorHudConfig config, List<ItemStack> armorStacks, int screenWidth, boolean editor) {
		return clampOriginX(config, measureLocalBounds(config, armorStacks, editor), screenWidth);
	}

	private static int renderY(ArmorHudConfig config, List<ItemStack> armorStacks, int screenHeight, boolean editor) {
		return clampOriginY(config, measureLocalBounds(config, armorStacks, editor), screenHeight);
	}

	public static int storedYFromVisualY(ArmorHudConfig config, List<ItemStack> armorStacks, int visualY) {
		return visualY;
	}

	private static void renderTransformed(GuiGraphicsExtractor graphics, ArmorHudConfig config, List<ItemStack> armorStacks, int x, int y, int hudWidth, int hudHeight, boolean editor) {
		List<BarRender> snappedBars = new ArrayList<>();
		List<WarningRender> snappedWarnings = new ArrayList<>();
		var pose = graphics.pose();
		pose.pushMatrix();
		pose.translate((float)Math.round(x), (float)Math.round(y));
		pose.scale(config.scale);
		if (config.rotation != 0.0f) {
			pose.translate(hudWidth / 2.0f, hudHeight / 2.0f);
			pose.rotate((float)Math.toRadians(config.rotation));
			pose.translate(-hudWidth / 2.0f, -hudHeight / 2.0f);
		}

		int slotW = slotWidth(config, armorStacks, editor);
		int strideX = slotW + config.spacing;
		int strideY = slotHeight(config, armorStacks, editor) + config.spacing;
		int maxTextWidth = maxDurabilityTextWidth(config, armorStacks, editor);
		for (int i = 0; i < armorStacks.size(); i++) {
			ItemStack stack = armorStacks.get(i);
			if (!shouldRenderStack(config, armorStacks, i, stack, editor)) {
				continue;
			}
			int slotX = config.alignment == HudAlignment.HORIZONTAL ? horizontalSlotX(config, armorStacks, i, strideX, editor) : 0;
			int slotY = config.alignment == HudAlignment.VERTICAL ? verticalSlotY(config, armorStacks, i, strideY, editor) : 0;
			renderSlot(graphics, config, i, stack, slotX, slotY, slotW, maxTextWidth, editor, snappedBars, snappedWarnings);
		}

		pose.popMatrix();

		if (config.rotation == 0.0f) {
			for (WarningRender warning : snappedWarnings) {
				int screenX = Math.round(x + warning.x() * config.scale);
				int screenY = Math.round(y + warning.y() * config.scale);
				drawWarningMarker(graphics, screenX, screenY, config, true);
			}
			for (BarRender bar : snappedBars) {
				int screenX = Math.round(x + bar.x() * config.scale);
				int screenY = Math.round(y + bar.y() * config.scale);
				int screenWidth = Math.max(1, Math.round(barWidth() * config.scale));
				drawSnappedDurabilityBar(graphics, config, bar.durability(), screenX, screenY, screenWidth);
			}
		}
	}

	public static String splitSlotId(int slotIndex) {
		return switch (slotIndex) {
			case 0 -> "split_offhand";
			case 1 -> "split_mainhand";
			case 2 -> "split_helmet";
			case 3 -> "split_chestplate";
			case 4 -> "split_leggings";
			case 5 -> "split_boots";
			default -> "split_slot_" + slotIndex;
		};
	}

	public static String splitSlotLabel(int slotIndex) {
		return switch (slotIndex) {
			case 0 -> "Offhand";
			case 1 -> "Main Hand";
			case 2 -> "Helmet";
			case 3 -> "Chestplate";
			case 4 -> "Leggings";
			case 5 -> "Boots";
			default -> "Slot " + slotIndex;
		};
	}

	public static boolean isSplitSlotConfigEnabled(ArmorHudConfig config, int slotIndex) {
		if (config == null) {
			return slotIndex >= 0 && slotIndex < ArmorHudConfig.SPLIT_SLOT_COUNT;
		}
		if (allSlotsDisabled(config)) {
			return slotIndex >= 2 && slotIndex <= 5;
		}
		return switch (slotIndex) {
			case 0 -> config.showOffhandItem;
			case 1 -> config.showMainHandItem;
			case 2 -> config.showHelmet;
			case 3 -> config.showChestplate;
			case 4 -> config.showLeggings;
			case 5 -> config.showBoots;
			default -> false;
		};
	}

	public static List<Integer> getSplitColumnSlots(ArmorHudConfig config, boolean leftCol) {
		boolean reverse = config != null && config.reverseArmorOrder;
		MainHandPosition mainPos = (config != null && config.mainHandPosition != null) ? config.mainHandPosition : MainHandPosition.ABOVE;
		MainHandPosition offPos = (config != null && config.offhandPosition != null) ? config.offhandPosition : MainHandPosition.ABOVE;
		int[] candidates;
		if (config != null && config.hotbarSplitMode == HotbarSplitMode.ARMOR_LEFT_HANDS_RIGHT) {
			if (leftCol) {
				candidates = reverse ? new int[]{5, 4, 3, 2} : new int[]{2, 3, 4, 5};
			} else {
				candidates = (offPos == MainHandPosition.ABOVE && mainPos == MainHandPosition.BELOW)
					? new int[]{0, 1}
					: new int[]{1, 0};
			}
		} else {
			if (leftCol) {
				int a0 = reverse ? 5 : 2;
				int a1 = reverse ? 4 : 3;
				candidates = mainPos == MainHandPosition.BELOW ? new int[]{a0, a1, 1} : new int[]{1, a0, a1};
			} else {
				int b0 = reverse ? 3 : 4;
				int b1 = reverse ? 2 : 5;
				candidates = offPos == MainHandPosition.BELOW ? new int[]{b0, b1, 0} : new int[]{0, b0, b1};
			}
		}
		List<Integer> out = new ArrayList<>(candidates.length);
		for (int idx : candidates) {
			if (isSplitSlotConfigEnabled(config, idx)) {
				out.add(idx);
			}
		}
		return out;
	}

	public static List<Integer> getOrderedSplitSlotsForEditor(ArmorHudConfig config) {
		List<Integer> left = getSplitColumnSlots(config, true);
		List<Integer> right = getSplitColumnSlots(config, false);
		List<Integer> ordered = new ArrayList<>(left.size() + right.size());
		ordered.addAll(left);
		ordered.addAll(right);
		return ordered;
	}

	public static List<ItemStack> editorSplitPreviewStacks(ArmorHudConfig config) {
		List<ItemStack> stacks = new ArrayList<>(6);
		Player player = Minecraft.getInstance().player;
		if (player != null) {
			stacks.addAll(collectArmorStacks(player));
		}
		while (stacks.size() < 6) {
			stacks.add(ItemStack.EMPTY);
		}
		for (int i = 0; i < 6; i++) {
			boolean enabled = isSplitSlotConfigEnabled(config, i);
			if (!enabled) {
				continue;
			}
			ItemStack existing = stacks.get(i);
			boolean usable = existing != null && !existing.isEmpty()
				&& (i != 1 || config == null || !config.mainHandToolsOnly || isToolOrWeapon(existing));
			if (!usable) {
				stacks.set(i, switch (i) {
					case 0 -> safePreviewItem(Items.SHIELD, 336);
					case 1 -> safePreviewItem(Items.DIAMOND_SWORD, 1561);
					case 2 -> safePreviewItem(Items.DIAMOND_HELMET, 363);
					case 3 -> safePreviewItem(Items.DIAMOND_CHESTPLATE, 528);
					case 4 -> safePreviewItem(Items.DIAMOND_LEGGINGS, 495);
					case 5 -> safePreviewItem(Items.DIAMOND_BOOTS, 429);
					default -> ItemStack.EMPTY;
				});
			}
		}
		return stacks;
	}

	public static List<SplitSlotPlacement> computeSplitPlacements(ArmorHudConfig config, List<ItemStack> stacks,
																  int screenWidth, int screenHeight, boolean editor) {
		if (config == null) {
			return List.of();
		}
		if (config.isVanillaStyle()) {
			return VanillaHotbarRenderer.computeSplitPlacements(config, stacks, screenWidth, screenHeight, editor);
		}
		List<Integer> leftSlots = getSplitColumnSlots(config, true);
		List<Integer> rightSlots = getSplitColumnSlots(config, false);
		if (leftSlots.isEmpty() && rightSlots.isEmpty()) {
			return List.of();
		}

		float scale = config.scale;
		int pad = config.padding;
		int slotW = 16 + pad * 2;
		int slotH = 16 + pad * 2 + (config.showDurabilityBar ? BAR_HEIGHT_SPACE : 0);
		int scaledSlotW = Math.max(1, Math.round(slotW * scale));
		int scaledSlotH = Math.max(1, Math.round(slotH * scale));
		int scaledGapY = Math.round(config.spacing * scale);
		int stepY = scaledSlotH + scaledGapY;

		boolean offhandPresent = isOffhandVisibleForSplit(stacks);
		boolean offhandOnLeft = isOffhandOnLeft();
		int leftShift = (offhandPresent && offhandOnLeft) ? 29 : 0;
		int rightShift = (offhandPresent && !offhandOnLeft) ? 29 : 0;

		int hotbarLeft = screenWidth / 2 - 91;
		int hotbarRight = screenWidth / 2 + 91;
		int gap = Math.clamp(config.hotbarSplitGap, 0, 24);
		int baseBottomY = screenHeight - 2;
		float textScale = textRenderScale(config);
		Font font = Minecraft.getInstance().font;

		List<SplitSlotPlacement> placements = new ArrayList<>(leftSlots.size() + rightSlots.size());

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
				int x = clampVisualX(leftDefaultX + config.getSplitSlotOffsetX(idx), scaledSlotW, screenWidth);
				int y = clampVisualY(defaultY + config.getSplitSlotOffsetY(idx), scaledSlotH, screenHeight);
				placements.add(new SplitSlotPlacement(idx, leftDefaultX, defaultY, x, y, scaledSlotW, scaledSlotH, pad, true, textGap));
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
				int x = clampVisualX(rightDefaultX + config.getSplitSlotOffsetX(idx), scaledSlotW, screenWidth);
				int y = clampVisualY(defaultY + config.getSplitSlotOffsetY(idx), scaledSlotH, screenHeight);
				placements.add(new SplitSlotPlacement(idx, rightDefaultX, defaultY, x, y, scaledSlotW, scaledSlotH, pad, false, textGap));
			}
		}

		return placements;
	}

	private static int maxSplitColumnTextWidth(ArmorHudConfig config, List<ItemStack> stacks, List<Integer> slotIndices,
											   Font font, float textScale, boolean editor) {
		if (stacks == null || stacks.isEmpty()) return 0;
		int maxW = 0;
		for (int idx : slotIndices) {
			if (idx < 0 || idx >= stacks.size()) continue;
			ItemStack st = stacks.get(idx);
			if (!shouldRenderStack(config, stacks, idx, st, editor)) continue;
			String t = slotReadoutText(config, idx, st, editor);
			if (!t.isEmpty()) {
				maxW = Math.max(maxW, scaledTextWidth(font, t, textScale));
			}
		}
		return maxW;
	}

	public static SplitSlotPlacement resolveSplitSlotPlacement(ArmorHudConfig config, List<ItemStack> stacks,
															   int slotIndex, int screenWidth, int screenHeight, boolean editor) {
		for (SplitSlotPlacement p : computeSplitPlacements(config, stacks, screenWidth, screenHeight, editor)) {
			if (p.slotIndex() == slotIndex) {
				return p;
			}
		}
		return null;
	}

	public static void renderSingleSplitSlot(GuiGraphicsExtractor g, ArmorHudConfig config, List<ItemStack> stacks,
											 int slotIndex, int screenWidth, int screenHeight, boolean editor) {
		if (config == null || stacks == null || slotIndex < 0 || slotIndex >= stacks.size()) {
			return;
		}
		if (config.isVanillaStyle()) {
			VanillaHotbarRenderer.renderSingleSplitSlot(g, config, stacks, slotIndex, screenWidth, screenHeight, editor);
			return;
		}
		SplitSlotPlacement p = resolveSplitSlotPlacement(config, stacks, slotIndex, screenWidth, screenHeight, editor);
		if (p == null) {
			return;
		}
		renderCustomSplitSlot(g, config, stacks, p, editor);
	}

	private static void renderHotbarSplit(GuiGraphicsExtractor g, ArmorHudConfig config, List<ItemStack> stacks, int screenWidth, int screenHeight, boolean editor) {
		if (stacks.size() < 6) return;
		List<SplitSlotPlacement> placements = computeSplitPlacements(config, stacks, screenWidth, screenHeight, editor);
		for (SplitSlotPlacement p : placements) {
			renderCustomSplitSlot(g, config, stacks, p, editor);
		}
	}

	private static void renderCustomSplitSlot(GuiGraphicsExtractor g, ArmorHudConfig config, List<ItemStack> stacks,
											  SplitSlotPlacement p, boolean editor) {
		int idx = p.slotIndex();
		if (idx < 0 || idx >= stacks.size()) return;
		ItemStack stack = stacks.get(idx);
		if (!shouldRenderStack(config, stacks, idx, stack, editor)) return;

		int pad = config.padding;
		int slotW = 16 + pad * 2;
		int slotH = 16 + pad * 2 + (config.showDurabilityBar ? BAR_HEIGHT_SPACE : 0);
		int textGap = p.textGap() > 0 ? p.textGap() : 4;
		float textScale = textRenderScale(config);
		int tH = textHeight(config);
		Font font = Minecraft.getInstance().font;

		var pose = g.pose();
		pose.pushMatrix();
		pose.translate((float) p.x(), (float) p.y());
		pose.scale(config.scale);

		int itemX = p.iconLocalX();
		int itemY = pad;

		if (config.showBackground) {
			drawBackground(g, config, itemX, itemY, 16, itemBackgroundHeight(config, stack, editor));
		}
		boolean warning = isWarningStack(config, stack);
		drawItemWithOptionalPulse(g, config, stack, itemX, itemY, warning);
		drawAmmoBadgeIfEnabled(g, config, idx, stack, itemX, itemY);

		if (shouldShowDurabilityBar(config, stack, editor)) {
			drawSnappedDurabilityBar(g, config, getDurabilityFraction(stack), barX(itemX), itemY + BAR_OFFSET_Y, barWidth());
		}

		String text = slotReadoutText(config, idx, stack, editor);
		if (!text.isEmpty()) {
			int textColor = slotReadoutColor(config, idx, stack);
			int textW = scaledTextWidth(font, text, textScale);
			int textX = p.iconOnLeft() ? (slotW + textGap) : (-textGap - textW);
			int textY = Math.max(0, (slotH - tH) / 2);
			drawScaledString(g, font, text, textX, textY, textScale, textColor);
		}
		if (warning) {
			int warnX = p.iconOnLeft() ? -12 : (slotW + 2);
			int warnY = Math.max(0, (slotH - 10) / 2);
			drawWarningMarker(g, warnX, warnY, config, true);
		}

		pose.popMatrix();
	}

	private static void renderSlot(GuiGraphicsExtractor graphics, ArmorHudConfig config, int index, ItemStack stack, int x, int y, int slotW, int maxTextWidth, boolean editor, List<BarRender> snappedBars, List<WarningRender> snappedWarnings) {
		if (stack.isEmpty()) {
			return;
		}

		int padding = config.padding;

		Font font = Minecraft.getInstance().font;
		String text = slotReadoutText(config, index, stack, editor);
		int itemX = computeItemX(config, x, padding, slotW, maxTextWidth);
		int itemY = y + padding;
		if (config.showBackground) {
			int backgroundHeight = itemBackgroundHeight(config, stack, editor);
			drawBackground(graphics, config, itemX, itemY, 16, backgroundHeight);
		}
		boolean warning = isWarningStack(config, stack);
		drawItemWithOptionalPulse(graphics, config, stack, itemX, itemY, warning);
		drawAmmoBadgeIfEnabled(graphics, config, index, stack, itemX, itemY);

		if (shouldShowDurabilityBar(config, stack, editor)) {
			if (config.rotation == 0.0f) {
				snappedBars.add(new BarRender(barX(itemX), itemY + barOffsetY(config, index), getDurabilityFraction(stack)));
			} else {
				drawDurabilityBar(graphics, config, stack, itemX, itemY, index);
			}
		}

		if (warning) {
			WarningRender wr = resolveWarningPos(config, stack, x, y, itemX, itemY, text, maxTextWidth, font, editor);
			if (config.rotation == 0.0f) {
				snappedWarnings.add(wr);
			} else {
				drawWarningMarker(graphics, wr.x(), wr.y(), config, true);
			}
		}

		if (!text.isEmpty()) {
			int textColor = slotReadoutColor(config, index, stack);
			float textScale = textRenderScale(config);
			int textWidth = scaledTextWidth(font, text, textScale);
			int textX = computeTextX(config, x, padding, itemX, maxTextWidth, textWidth);
			int textY = config.durabilityTextPosition == DurabilityTextPosition.BELOW
				? itemY + 16 + padding + 4
				: itemY + (16 - textHeight(config)) / 2;
			drawScaledString(graphics, font, text, textX, textY, textScale, textColor);
		}
	}

	private static WarningRender resolveWarningPos(ArmorHudConfig config, ItemStack stack, int slotX, int slotY, int itemX, int itemY, String text, int maxTextWidth, Font font, boolean editor) {
		boolean hasText = text != null && !text.isEmpty();
		int textWidth = hasText ? scaledTextWidth(font, text, textRenderScale(config)) : 0;

		WarningPosition pos = config.warningPosition != null ? config.warningPosition : WarningPosition.AUTO;
		if (pos == WarningPosition.AUTO) {
			if (hasText) {
				pos = switch (config.durabilityTextPosition) {
					case RIGHT -> WarningPosition.LEFT;
					case LEFT -> WarningPosition.RIGHT;
					case BELOW -> WarningPosition.ABOVE;
				};
			} else {
				pos = config.alignment == HudAlignment.HORIZONTAL ? WarningPosition.ABOVE : WarningPosition.RIGHT;
			}
		}

		int warningX;
		int warningY;
		switch (pos) {
			case LEFT -> {
				warningX = (hasText && config.durabilityTextPosition == DurabilityTextPosition.LEFT)
					? (slotX + config.padding + maxTextWidth - textWidth - 12)
					: (slotX - 12);
				warningY = itemY + 4;
			}
			case RIGHT -> {
				warningX = (hasText && config.durabilityTextPosition == DurabilityTextPosition.RIGHT)
					? (itemX + 16 + 4 + textWidth + 3)
					: (itemX + 16 + config.padding + 4);
				warningY = itemY + 4;
			}
			case ABOVE -> {
				warningX = itemX + 4;
				warningY = slotY - 10;
			}
			case BELOW -> {
				warningX = itemX + 4;
				if (hasText && config.durabilityTextPosition == DurabilityTextPosition.BELOW) {
					warningY = itemY + 16 + config.padding + 4 + textHeight(config) + 2;
				} else {
					warningY = itemY + (shouldShowDurabilityBar(config, stack, editor) ? BAR_OFFSET_Y + 2 : 16) + 2;
				}
			}
			default -> {
				warningX = itemX + 18;
				warningY = itemY + 4;
			}
		}
		return new WarningRender(warningX, warningY);
	}

	private static boolean isWarningStack(ArmorHudConfig config, ItemStack stack) {
		if (!config.durabilityWarning || stack.isEmpty() || !stack.isDamageableItem()) {
			return false;
		}
		int maxDamage = stack.getMaxDamage();
		if (maxDamage <= 0) {
			return false;
		}
		int remaining = Math.max(0, maxDamage - stack.getDamageValue());
		int percent = (int) Math.ceil(remaining * 100.0 / maxDamage);
		return percent <= config.durabilityWarningThreshold;
	}

	static void drawWarningMarker(GuiGraphicsExtractor graphics, int x, int y, ArmorHudConfig config, boolean applyPulseOffset) {
		boolean pulsing = config != null && config.pulseLowDurabilityIcon;
		float pulse = pulsing ? computeWarningPulse(config) : 0.0f;
		int dy = (applyPulseOffset && pulsing) ? Math.round((pulse - 0.5f) * 2.0f) : 0;
		int py = y + dy;
		int bgColor = pulsing ? (pulse > 0.5f ? 0xFFFF4040 : 0xFFB01020) : 0xFFE51F2F;
		if (pulsing && pulse > 0.6f) {
			graphics.fill(x - 1, py + 1, x + 10, py + 8, 0x55FF4040);
		}
		graphics.fill(x + 3, py, x + 6, py + 1, bgColor);
		graphics.fill(x + 1, py + 1, x + 8, py + 2, bgColor);
		graphics.fill(x, py + 2, x + 9, py + 7, bgColor);
		graphics.fill(x + 1, py + 7, x + 8, py + 8, bgColor);
		graphics.fill(x + 3, py + 8, x + 6, py + 9, bgColor);
		graphics.fill(x + 4, py + 2, x + 5, py + 6, 0xFFFFFFFF);
		graphics.fill(x + 4, py + 7, x + 5, py + 8, 0xFFFFFFFF);
	}

	private static void drawScaledString(GuiGraphicsExtractor graphics, Font font, String text, int x, int y, float scale, int color) {
		var pose = graphics.pose();
		pose.pushMatrix();
		pose.translate(x, y);
		pose.scale(scale, scale);
		graphics.text(font, text, 1, 1, 0x99000000, false);
		graphics.text(font, text, 0, 0, color, false);
		pose.popMatrix();
	}

	private static int itemBackgroundHeight(ArmorHudConfig config, ItemStack stack, boolean editor) {
		if (shouldShowDurabilityBar(config, stack, editor)) {
			return BAR_OFFSET_Y + 2;
		}
		return 16;
	}

	private static void drawBackground(GuiGraphicsExtractor graphics, ArmorHudConfig config, int x, int y, int width, int height) {
		int alpha = Math.round(config.backgroundOpacity * 255.0f) & 0xFF;
		if (alpha > 0) {
			int color = (alpha << 24) | 0x05070D;
			graphics.fill(x, y, x + width, y + height, color);
		}
	}

	public static boolean isToolOrWeapon(ItemStack stack) {
		if (stack.isEmpty() || !stack.isDamageableItem()) {
			return false;
		}
		Player player = Minecraft.getInstance().player;
		if (player != null) {
			EquipmentSlot slot = player.getEquipmentSlotForItem(stack);
			if (slot == EquipmentSlot.HEAD || slot == EquipmentSlot.CHEST || slot == EquipmentSlot.LEGS || slot == EquipmentSlot.FEET) {
				return false;
			}
		}
		return true;
	}

	private static int verticalLayoutSlots(ArmorHudConfig config, List<ItemStack> armorStacks, boolean editor) {
		int slots = visibleHandRows(config, armorStacks, editor);
		for (int i = 2; i < armorStacks.size(); i++) {
			if (shouldRenderStack(config, armorStacks, i, armorStacks.get(i), editor)) {
				slots++;
			}
		}
		return Math.max(1, slots);
	}

	private static int visibleHandRows(ArmorHudConfig config, List<ItemStack> armorStacks, boolean editor) {
		int rows = 0;
		if (armorStacks.size() > 1 && shouldRenderStack(config, armorStacks, 1, armorStacks.get(1), editor)) {
			rows++;
		}
		if (armorStacks.size() > 0 && shouldRenderStack(config, armorStacks, 0, armorStacks.get(0), editor)) {
			rows++;
		}
		return rows;
	}

	private static int horizontalLayoutSlots(ArmorHudConfig config, List<ItemStack> armorStacks, boolean editor) {
		int slots = 0;
		for (int i = 0; i < armorStacks.size(); i++) {
			ItemStack stack = armorStacks.get(i);
			if (shouldRenderStack(config, armorStacks, i, stack, editor)) {
				slots++;
			}
		}
		return Math.max(1, slots);
	}

	private static int visibleArmorRows(ArmorHudConfig config, List<ItemStack> armorStacks, boolean editor) {
		int rows = 0;
		for (int i = 2; i < armorStacks.size(); i++) {
			if (shouldRenderStack(config, armorStacks, i, armorStacks.get(i), editor)) {
				rows++;
			}
		}
		return rows;
	}

	private static int handSlotOffset(ArmorHudConfig config, List<ItemStack> armorStacks, int index, int stride, boolean editor) {
		MainHandPosition offPos = config.offhandPosition != null ? config.offhandPosition : MainHandPosition.ABOVE;
		MainHandPosition mainPos = config.mainHandPosition != null ? config.mainHandPosition : MainHandPosition.ABOVE;
		int armorRows = visibleArmorRows(config, armorStacks, editor);
		if (index == 0) {
			// Offhand always has inner priority directly adjacent to armor
			return (offPos == MainHandPosition.BELOW ? armorRows : -1) * stride;
		}
		if (index == 1) {
			boolean offhandVisible = !armorStacks.isEmpty() && shouldRenderStack(config, armorStacks, 0, armorStacks.get(0), editor);
			if (mainPos == MainHandPosition.BELOW) {
				boolean offhandAlsoBelow = offhandVisible && offPos == MainHandPosition.BELOW;
				return (armorRows + (offhandAlsoBelow ? 1 : 0)) * stride;
			}
			boolean offhandAlsoAbove = offhandVisible && offPos == MainHandPosition.ABOVE;
			return (offhandAlsoAbove ? -2 : -1) * stride;
		}
		return 0;
	}

	private static int verticalSlotY(ArmorHudConfig config, List<ItemStack> armorStacks, int index, int strideY, boolean editor) {
		return index >= 2 ? armorVisualIndex(config, armorStacks, index, editor) * strideY : handSlotOffset(config, armorStacks, index, strideY, editor);
	}

	private static int horizontalSlotX(ArmorHudConfig config, List<ItemStack> armorStacks, int index, int strideX, boolean editor) {
		return index >= 2 ? armorVisualIndex(config, armorStacks, index, editor) * strideX : handSlotOffset(config, armorStacks, index, strideX, editor);
	}

	private static int armorVisualIndex(ArmorHudConfig config, List<ItemStack> armorStacks, int index, boolean editor) {
		int count = 0;
		if (config != null && config.reverseArmorOrder) {
			int limit = Math.min(5, armorStacks.size() - 1);
			for (int k = index + 1; k <= limit; k++) {
				if (shouldRenderStack(config, armorStacks, k, armorStacks.get(k), editor)) {
					count++;
				}
			}
		} else {
			for (int k = 2; k < index; k++) {
				if (shouldRenderStack(config, armorStacks, k, armorStacks.get(k), editor)) {
					count++;
				}
			}
		}
		return count;
	}

	private static int countVisible(ArmorHudConfig config, List<ItemStack> armorStacks, boolean editor) {
		int count = 0;
		for (int i = 0; i < armorStacks.size(); i++) {
			if (shouldRenderStack(config, armorStacks, i, armorStacks.get(i), editor)) {
				count++;
			}
		}
		return count;
	}

	static boolean isArmorSlotEnabled(ArmorHudConfig config, int index) {
		if (config == null) return true;
		return switch (index) {
			case 2 -> config.showHelmet;
			case 3 -> config.showChestplate;
			case 4 -> config.showLeggings;
			case 5 -> config.showBoots;
			default -> true;
		};
	}

	static boolean allSlotsDisabled(ArmorHudConfig config) {
		return config != null
			&& !config.showHelmet
			&& !config.showChestplate
			&& !config.showLeggings
			&& !config.showBoots
			&& !config.showOffhandItem
			&& !config.showMainHandItem;
	}

	public static boolean shouldShowDurabilityBar(ArmorHudConfig config, ItemStack stack, boolean editor) {
		if (config == null || !config.showDurabilityBar || stack == null || stack.isEmpty() || !stack.isDamageableItem()) {
			return false;
		}
		return editor || !config.hideDurabilityBarAtFull || stack.getDamageValue() > 0;
	}

	static boolean isFullDurabilityHidden(ArmorHudConfig config, ItemStack stack, boolean editor) {
		return !editor && config != null && config.hideWhenFullDurability
			&& stack != null && !stack.isEmpty()
			&& stack.isDamageableItem() && stack.getDamageValue() == 0;
	}

	private static boolean shouldRenderStack(ArmorHudConfig config, List<ItemStack> armorStacks, int index, ItemStack stack, boolean editor) {
		if (stack == null || stack.isEmpty()) {
			return false;
		}
		if (index == 0) {
			return config.showOffhandItem;
		}
		if (index == 1) {
			if (!config.showMainHandItem) {
				return false;
			}
			if (config.mainHandToolsOnly && !isToolOrWeapon(stack)) {
				return false;
			}
			return true;
		}
		return isArmorSlotEnabled(config, index) || (editor && allSlotsDisabled(config));
	}

	private static boolean hasVisibleStack(ArmorHudConfig config, List<ItemStack> armorStacks, boolean editor) {
		for (int i = 0; i < armorStacks.size(); i++) {
			if (shouldRenderStack(config, armorStacks, i, armorStacks.get(i), editor)) {
				return true;
			}
		}
		return false;
	}

	static int resolveHandItemCount(ItemStack stack, boolean countInventory) {
		if (stack == null || stack.isEmpty()) {
			return 0;
		}
		int baseCount = Math.max(1, stack.getCount());
		if (!countInventory) {
			return baseCount;
		}
		Minecraft client = Minecraft.getInstance();
		Player player = client != null ? client.player : null;
		if (player == null) {
			return baseCount;
		}
		var inv = player.getInventory();
		int size = inv.getContainerSize();
		int total = 0;
		for (int s = 0; s < size; s++) {
			ItemStack invStack = inv.getItem(s);
			if (!invStack.isEmpty() && ItemStack.isSameItemSameComponents(invStack, stack)) {
				total += invStack.getCount();
			}
		}
		return total > 0 ? total : baseCount;
	}

	static String slotReadoutText(ArmorHudConfig config, int slotIndex, ItemStack stack) {
		return slotReadoutText(config, slotIndex, stack, true);
	}

	public static String slotReadoutText(ArmorHudConfig config, int slotIndex, ItemStack stack, boolean editor) {
		if (config == null || stack == null || stack.isEmpty()) {
			return "";
		}
		if ((slotIndex == 0 || slotIndex == 1) && config.showBowArrowCount && isRangedAmmoWeapon(stack)) {
			AmmoInfo info = resolveAmmoInfo(config, stack);
			return info != null ? info.text() : "";
		}
		if ((slotIndex == 0 || slotIndex == 1) && config.showTotemCount && stack.is(Items.TOTEM_OF_UNDYING)) {
			return String.valueOf(countTotalTotems(stack));
		}
		if (stack.isDamageableItem()) {
			if (isFullDurabilityHidden(config, stack, editor)) {
				return "";
			}
			return config.durabilityMode != DurabilityMode.NONE
				? formatDurability(stack, config.durabilityMode)
				: "";
		}
		if ((slotIndex == 0 || slotIndex == 1) && config.showStackCount) {
			return String.valueOf(resolveHandItemCount(stack, config.countMatchingInventoryItems));
		}
		return "";
	}

	static int slotReadoutColor(ArmorHudConfig config, ItemStack stack) {
		return slotReadoutColor(config, -1, stack);
	}

	static int slotReadoutColor(ArmorHudConfig config, int slotIndex, ItemStack stack) {
		if (config != null && (slotIndex == 0 || slotIndex == 1) && config.showBowArrowCount && isRangedAmmoWeapon(stack)) {
			AmmoInfo info = resolveAmmoInfo(config, stack);
			if (info != null) {
				return info.color();
			}
		}
		if (config != null && stack != null && stack.isDamageableItem() && config.matchTextColorToBar) {
			return resolveDurabilityColor(config, getDurabilityFraction(stack));
		}
		return 0xFFFFFFFF;
	}

	static float computeWarningPulse(ArmorHudConfig config) {
		float speed = config != null ? Math.clamp(config.pulseSpeed, 0.5f, 3.0f) : 1.0f;
		double t = (System.currentTimeMillis() % 60_000L) / 1000.0 * 5.0 * speed;
		return 0.5f + 0.5f * (float) Math.sin(t);
	}

	static void drawPulsingWarningBackdrop(GuiGraphicsExtractor g, int itemX, int itemY, float pulse) {
		int redAlpha = Math.round((0.18f + 0.42f * pulse) * 255.0f);
		int fill = (redAlpha << 24) | 0xFF2B2B;
		int borderAlpha = Math.round((0.35f + 0.60f * pulse) * 255.0f);
		int border = (borderAlpha << 24) | 0xFF4040;
		int x0 = itemX - 1;
		int y0 = itemY - 1;
		int x1 = itemX + 17;
		int y1 = itemY + 17;
		g.fill(x0, y0, x1, y1, fill);
		g.fill(x0, y0, x1, y0 + 1, border);
		g.fill(x0, y1 - 1, x1, y1, border);
		g.fill(x0, y0 + 1, x0 + 1, y1 - 1, border);
		g.fill(x1 - 1, y0 + 1, x1, y1 - 1, border);
	}

	static void drawItemWithOptionalPulse(GuiGraphicsExtractor g, ArmorHudConfig config, ItemStack stack, int itemX, int itemY, boolean warning) {
		if (warning && config != null && config.pulseLowDurabilityIcon) {
			float pulse = computeWarningPulse(config);
			drawPulsingWarningBackdrop(g, itemX, itemY, pulse);
			float s = 1.0f + 0.08f * pulse;
			var pose = g.pose();
			pose.pushMatrix();
			pose.translate(itemX + 8.0f, itemY + 8.0f);
			pose.scale(s, s);
			pose.translate(-(itemX + 8.0f), -(itemY + 8.0f));
			g.item(stack, itemX, itemY);
			pose.popMatrix();
			return;
		}
		g.item(stack, itemX, itemY);
	}

	private static int barX(int itemX) {
		return itemX + 2;
	}

	private static int barWidth() {
		return 12;
	}

	private static int barOffsetY(ArmorHudConfig config, int index) {
		if (config.alignment == HudAlignment.VERTICAL && (index == 2 || index == 5)) {
			return BAR_OFFSET_Y - 2;
		}
		return BAR_OFFSET_Y;
	}

	private static void drawDurabilityBar(GuiGraphicsExtractor graphics, ArmorHudConfig config, ItemStack stack, int itemX, int itemY, int index) {
		float durability = getDurabilityFraction(stack);
		int x = barX(itemX);
		int y = itemY + barOffsetY(config, index);
		int width = barWidth();
		drawSnappedDurabilityBar(graphics, config, durability, x, y, width);
	}

	private static void drawSnappedDurabilityBar(GuiGraphicsExtractor graphics, ArmorHudConfig config, float durability, int x, int y, int width) {
		int background = 0xFF000000;
		int fill = resolveDurabilityColor(config, durability);

		var pose = graphics.pose();
		pose.pushMatrix();
		
		graphics.fill(x, y, x + width, y + 2, background);
		int fillWidth = Math.max(1, Math.round(width * durability));
		graphics.fill(x, y, x + fillWidth, y + 1, fill);
		pose.popMatrix();
	}

	private static float getDurabilityFraction(ItemStack stack) {
		int maxDamage = stack.getMaxDamage();
		if (maxDamage <= 0) {
			return 1.0f;
		}
		return 1.0f - (float) stack.getDamageValue() / maxDamage;
	}

	public static int resolveDurabilityColor(ArmorHudConfig config, float fraction) {
		if (config != null && config.customDurabilityColors) {
			float pct = fraction * 100.0f;
			if (pct >= config.thresholdHigh) {
				return config.colorHigh | 0xFF000000;
			}
			if (pct >= config.thresholdMedium) {
				return config.colorMedium | 0xFF000000;
			}
			if (pct >= config.thresholdLow) {
				return config.colorLow | 0xFF000000;
			}
			return config.colorCritical | 0xFF000000;
		}
		if (fraction >= 0.8f) {
			return 0xFF35FF5A;
		}
		if (fraction >= 0.6f) {
			return 0xFFB7FF3A;
		}
		if (fraction >= 0.4f) {
			return 0xFFFFE24A;
		}
		if (fraction >= 0.2f) {
			return 0xFFFFA033;
		}
		return 0xFFFF3B3B;
	}

	private static int clamp(int value, int min, int max) {
		return Math.max(min, Math.min(max, value));
	}

	public static String formatDurability(ItemStack stack, DurabilityMode mode) {
		if (stack == null || stack.isEmpty() || !stack.isDamageableItem() || mode == null || mode == DurabilityMode.NONE) {
			return "";
		}
		int max = stack.getMaxDamage();
		if (max <= 0) {
			return "";
		}
		int remaining = Math.max(0, max - stack.getDamageValue());
		return switch (mode) {
			case PERCENTAGE -> Math.round(getDurabilityFraction(stack) * 100) + "%";
			case NUMERIC -> String.valueOf(remaining);
			case CURRENT_MAX -> remaining + "/" + max;
			case NONE -> "";
		};
	}

	public static List<ItemStack> previewStacks() {
		return previewStacks(com.github.astrolddd.cleanhud.config.ConfigManager.get());
	}

	public static List<ItemStack> previewStacks(ArmorHudConfig config) {
		Player player = Minecraft.getInstance().player;
		if (player != null) {
			List<ItemStack> actual = collectArmorStacks(player);
			if (config != null && (countVisible(config, actual, true) > 0 || (config.isVanillaStyle() && !VanillaHotbarRenderer.collectSlots(config, actual, true).isEmpty()))) {
				return actual;
			}
		}

		boolean anyArmorEnabled = config == null || config.showHelmet || config.showChestplate || config.showLeggings || config.showBoots;
		boolean fallbackAllArmor = !anyArmorEnabled && allSlotsDisabled(config);
		List<ItemStack> preview = new ArrayList<>(6);
		preview.add((!anyArmorEnabled && config != null && config.showOffhandItem) ? safePreviewItem(net.minecraft.world.item.Items.SHIELD, 336) : ItemStack.EMPTY);
		preview.add((!anyArmorEnabled && config != null && config.showMainHandItem) ? safePreviewItem(net.minecraft.world.item.Items.DIAMOND_SWORD, 1561) : ItemStack.EMPTY);
		preview.add((config == null || config.showHelmet || fallbackAllArmor) ? safePreviewItem(net.minecraft.world.item.Items.DIAMOND_HELMET, 363) : ItemStack.EMPTY);
		preview.add((config == null || config.showChestplate || fallbackAllArmor) ? safePreviewItem(net.minecraft.world.item.Items.DIAMOND_CHESTPLATE, 528) : ItemStack.EMPTY);
		preview.add((config == null || config.showLeggings || fallbackAllArmor) ? safePreviewItem(net.minecraft.world.item.Items.DIAMOND_LEGGINGS, 495) : ItemStack.EMPTY);
		preview.add((config == null || config.showBoots || fallbackAllArmor) ? safePreviewItem(net.minecraft.world.item.Items.DIAMOND_BOOTS, 429) : ItemStack.EMPTY);
		return preview;
	}

	private static ItemStack safePreviewItem(net.minecraft.world.item.Item item, int maxDamage) {
		try {
			ItemStack stack = item.getDefaultInstance();
			if (stack != null && !stack.isEmpty()) {
				stack.setDamageValue(0);
				return stack;
			}
		} catch (Throwable ignored) {
		}
		net.minecraft.core.Holder<net.minecraft.world.item.Item> holder = net.minecraft.core.Holder.direct(item, net.minecraft.core.component.DataComponentMap.EMPTY);
		ItemStack stack = new ItemStack(holder);
		stack.set(net.minecraft.core.component.DataComponents.MAX_DAMAGE, maxDamage);
		stack.set(net.minecraft.core.component.DataComponents.DAMAGE, 0);
		stack.set(net.minecraft.core.component.DataComponents.ITEM_MODEL, net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item));
		return stack;
	}
}
