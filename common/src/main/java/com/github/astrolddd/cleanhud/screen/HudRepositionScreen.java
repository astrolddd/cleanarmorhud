package com.github.astrolddd.cleanhud.screen;

import com.astrolddd.vanadium.anim.Anim;
import com.astrolddd.vanadium.draw.Draw;
import com.astrolddd.vanadium.theme.UiTheme;
import com.astrolddd.vanadium.util.InputCompat;
import com.astrolddd.vanadium.widget.RoundedButton;
import com.github.astrolddd.cleanhud.config.ArmorHudConfig;
import com.github.astrolddd.cleanhud.config.ConfigManager;
import com.github.astrolddd.cleanhud.hud.ArmorHudRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Locale;

public class HudRepositionScreen extends Screen {
	private static final int TEXT_COLOR = 0xFFF2F2F5;
	private static final int TEXT_DIM_COLOR = 0xCCF2F2F5;
	private static final int BOX_PAD = 4;
	private static final int HANDLE_HIT_RADIUS = 7;
	private static final float MIN_SCALE = 0.50f;
	private static final float MAX_SCALE = 2.50f;
	private static final long DOUBLE_CLICK_WINDOW_MS = 350L;

	private enum InteractionMode {
		NONE,
		MOVE,
		RESIZE_TL,
		RESIZE_BR,
		RESIZE_DOUBLE_CLICK
	}

	private final Screen parent;
	private final ArmorHudConfig config;
	private final Runnable onApply;
	private InteractionMode mode = InteractionMode.NONE;
	private int dragOffsetX;
	private int dragOffsetY;
	private float startScale;
	private double fixedCornerX;
	private double fixedCornerY;
	private double startVecX;
	private double startVecY;
	private double anchorCenterX;
	private double anchorCenterY;
	private double startRadialDist;
	private long lastHudClickMillis;
	private RoundedButton doneButton;

	public HudRepositionScreen(Screen parent, ArmorHudConfig config) {
		this(parent, config, ConfigManager::save);
	}

	public HudRepositionScreen(Screen parent, ArmorHudConfig config, Runnable onApply) {
		super(Component.translatable("screen.cleanhud.reposition"));
		this.parent = parent;
		this.config = config;
		this.onApply = onApply;
	}

	@Override
	protected void init() {
		int btnW = 104;
		int btnH = 24;
		doneButton = new RoundedButton(width / 2 - btnW / 2, height - 38, btnW, btnH,
			Component.translatable("gui.cleanhud.done"),
			button -> {
				applyAndReturn();
				com.astrolddd.vanadium.screen.BaseConfigScreen.openScreen(minecraft, parent);
			}
		) {
			private float hoverBlend = 0.0f;
			private long lastNanos = 0L;

			@Override
			public void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
				if (!visible) {
					return;
				}
				updateHover(mouseX, mouseY);
				long now = System.nanoTime();
				float dt = lastNanos == 0L ? 0.016f : Math.min(0.05f, (now - lastNanos) / 1_000_000_000.0f);
				lastNanos = now;
				hoverBlend = Anim.lerp(hoverBlend, hovered && enabled ? 1.0f : 0.0f, Math.min(1.0f, dt * 16.0f));

				int bgColor = Anim.lerpColor(0xD815171F, 0xEC242836, hoverBlend);
				int borderColor = Anim.lerpColor(0x38FFFFFF, 0x66FFFFFF, hoverBlend);
				boolean modern = UiTheme.isModernStyle();
				if (modern) {
					Draw.pill(g, x, y, width, height, borderColor);
					Draw.pill(g, x + 1, y + 1, width - 2, height - 2, bgColor);
				} else {
					Draw.roundedRect(g, x, y, width, height, UiTheme.RADIUS_INPUT, borderColor);
					Draw.roundedRect(g, x + 1, y + 1, width - 2, height - 2, Math.max(0, UiTheme.RADIUS_INPUT - 1), bgColor);
				}

				Font f = Minecraft.getInstance().font;
				Component msg = UiTheme.text(getMessage());
				int textWidth = f.width(msg);
				int textX = x + (width - textWidth) / 2;
				int textY = y + (height - 8) / 2;
				g.text(f, msg, textX, textY, 0xFFF2F2F5, false);
			}
		};
	}

	@Override
	public void extractTransparentBackground(GuiGraphicsExtractor extractor) {
	}

	@Override
	protected void extractMenuBackground(GuiGraphicsExtractor extractor, int x, int y, int width, int height) {
	}

	@Override
	protected void extractBlurredBackground(GuiGraphicsExtractor extractor) {
	}

	public void extractBackground(GuiGraphicsExtractor graphics) {
	}

	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
	}

	public void extractRenderState(GuiGraphicsExtractor graphics) {
		extractRenderState(graphics, com.astrolddd.vanadium.screen.BaseConfigScreen.readMouseX(graphics),
			com.astrolddd.vanadium.screen.BaseConfigScreen.readMouseY(graphics),
			com.astrolddd.vanadium.screen.BaseConfigScreen.readDelta(graphics));
	}

	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		graphics.fill(0, 0, width, height, 0x28000000);

		Component titleComp = UiTheme.text(Component.translatable("screen.cleanhud.reposition.hint"));
		Component subComp = UiTheme.text(Component.translatable("screen.cleanhud.reposition.subhint"));
		graphics.centeredText(font, titleComp, width / 2, 16, TEXT_COLOR);
		graphics.centeredText(font, subComp, width / 2, 30, TEXT_DIM_COLOR);

		List<ItemStack> preview = ArmorHudRenderer.previewStacks(config);
		ArmorHudRenderer.renderEditor(graphics, config, preview, width, height);

		ArmorHudRenderer.HudBounds hudBounds = ArmorHudRenderer.visualBounds(config, preview, width, height);
		int hudX = hudBounds.x();
		int hudY = hudBounds.y();
		int hudWidth = hudBounds.width();
		int hudHeight = hudBounds.height();

		int boxLeft = hudX - BOX_PAD;
		int boxTop = hudY - BOX_PAD;
		int boxRight = hudX + hudWidth + BOX_PAD;
		int boxBottom = hudY + hudHeight + BOX_PAD;

		boolean hoverTl = isHoveringHandle(mouseX, mouseY, boxLeft, boxTop);
		boolean hoverBr = isHoveringHandle(mouseX, mouseY, boxRight, boxBottom);
		boolean hoverBox = isHoveringHud(mouseX, mouseY, boxLeft, boxTop, boxRight, boxBottom);
		boolean active = mode != InteractionMode.NONE || hoverTl || hoverBr || hoverBox;

		int boxFill = active ? 0x18FFFFFF : 0x0AFFFFFF;
		int borderColor = (mode == InteractionMode.RESIZE_TL || mode == InteractionMode.RESIZE_BR || mode == InteractionMode.RESIZE_DOUBLE_CLICK)
			? UiTheme.ACCENT
			: (active ? 0xEEFFFFFF : 0x99FFFFFF);

		graphics.fill(boxLeft, boxTop, boxRight, boxBottom, boxFill);
		graphics.fill(boxLeft, boxTop, boxRight, boxTop + 1, borderColor);
		graphics.fill(boxLeft, boxBottom - 1, boxRight, boxBottom, borderColor);
		graphics.fill(boxLeft, boxTop, boxLeft + 1, boxBottom, borderColor);
		graphics.fill(boxRight - 1, boxTop, boxRight, boxBottom, borderColor);

		drawCornerHandle(graphics, boxLeft, boxTop, hoverTl || mode == InteractionMode.RESIZE_TL);
		drawCornerHandle(graphics, boxRight, boxBottom, hoverBr || mode == InteractionMode.RESIZE_BR);

		if (active) {
			String scaleStr = String.format(Locale.ROOT, "%.2fx", config.scale);
			Component scaleComp = UiTheme.text(scaleStr);
			int pillW = font.width(scaleComp) + 10;
			int pillH = 14;
			int pillX = MthClamp(boxRight - pillW, 4, Math.max(4, width - pillW - 4));
			int pillY = boxTop - pillH - 4 >= 4 ? boxTop - pillH - 4 : Math.min(height - pillH - 4, boxBottom + 4);
			graphics.fill(pillX, pillY, pillX + pillW, pillY + pillH, 0xCC12141B);
			graphics.text(font, scaleComp, pillX + 5, pillY + 3, TEXT_COLOR, false);
		}

		if (doneButton != null) {
			doneButton.extractWidgetRenderState(graphics, mouseX, mouseY, partialTick);
		}
	}

	private void drawCornerHandle(GuiGraphicsExtractor graphics, int cx, int cy, boolean highlighted) {
		int outerColor = 0xE60D0F15;
		int fillColor = highlighted ? UiTheme.ACCENT : 0xFFF2F2F5;
		int centerColor = highlighted ? 0xFFF2F2F5 : 0xFF1A1D26;
		graphics.fill(cx - 4, cy - 4, cx + 4, cy + 4, outerColor);
		graphics.fill(cx - 3, cy - 3, cx + 3, cy + 3, fillColor);
		graphics.fill(cx - 1, cy - 1, cx + 1, cy + 1, centerColor);
	}

	private boolean isHoveringHandle(int mouseX, int mouseY, int cx, int cy) {
		return Math.abs(mouseX - cx) <= HANDLE_HIT_RADIUS && Math.abs(mouseY - cy) <= HANDLE_HIT_RADIUS;
	}

	private boolean isHoveringHud(int mouseX, int mouseY, int left, int top, int right, int bottom) {
		return mouseX >= left && mouseX <= right && mouseY >= top && mouseY <= bottom;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
		if (doneButton != null && doneButton.mouseClicked(event, doubled)) {
			return true;
		}

		if (event.button() == InputCompat.MOUSE_BUTTON_LEFT || event.button() == InputCompat.MOUSE_BUTTON_RIGHT) {
			int mx = (int) event.x();
			int my = (int) event.y();
			List<ItemStack> preview = ArmorHudRenderer.previewStacks(config);
			ArmorHudRenderer.HudBounds hudBounds = ArmorHudRenderer.visualBounds(config, preview, width, height);
			int hudX = hudBounds.x();
			int hudY = hudBounds.y();
			int hudWidth = hudBounds.width();
			int hudHeight = hudBounds.height();

			int boxLeft = hudX - BOX_PAD;
			int boxTop = hudY - BOX_PAD;
			int boxRight = hudX + hudWidth + BOX_PAD;
			int boxBottom = hudY + hudHeight + BOX_PAD;

			if (isHoveringHandle(mx, my, boxLeft, boxTop)) {
				mode = InteractionMode.RESIZE_TL;
				startScale = config.scale;
				fixedCornerX = hudX + hudWidth;
				fixedCornerY = hudY + hudHeight;
				startVecX = -Math.max(12.0, hudWidth);
				startVecY = -Math.max(12.0, hudHeight);
				return true;
			}

			if (isHoveringHandle(mx, my, boxRight, boxBottom)) {
				mode = InteractionMode.RESIZE_BR;
				startScale = config.scale;
				fixedCornerX = hudX;
				fixedCornerY = hudY;
				startVecX = Math.max(12.0, hudWidth);
				startVecY = Math.max(12.0, hudHeight);
				return true;
			}

			if (isHoveringHud(mx, my, boxLeft, boxTop, boxRight, boxBottom)) {
				long now = System.currentTimeMillis();
				boolean isDoubleClick = doubled || (now - lastHudClickMillis <= DOUBLE_CLICK_WINDOW_MS);
				lastHudClickMillis = now;
				if (isDoubleClick) {
					mode = InteractionMode.RESIZE_DOUBLE_CLICK;
					startScale = config.scale;
					anchorCenterX = hudX + hudWidth / 2.0;
					anchorCenterY = hudY + hudHeight / 2.0;
					startRadialDist = Math.hypot(event.x() - anchorCenterX, event.y() - anchorCenterY);
				} else {
					mode = InteractionMode.MOVE;
					dragOffsetX = mx - hudX;
					dragOffsetY = my - hudY;
				}
				return true;
			}
		}
		return super.mouseClicked(event, doubled);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
		if (mode == InteractionMode.NONE) {
			return super.mouseDragged(event, dragX, dragY);
		}

		List<ItemStack> preview = ArmorHudRenderer.previewStacks(config);
		if (mode == InteractionMode.MOVE) {
			ArmorHudRenderer.HudBounds hudBounds = ArmorHudRenderer.visualBounds(config, preview, width, height);
			int desiredX = ArmorHudRenderer.clampVisualX((int) event.x() - dragOffsetX, hudBounds.width(), width);
			int desiredY = ArmorHudRenderer.clampVisualY((int) event.y() - dragOffsetY, hudBounds.height(), height);
			int anchorX = desiredX - hudBounds.offsetX();
			int anchorY = ArmorHudRenderer.storedYFromVisualY(config, preview, desiredY - hudBounds.offsetY());
			config.setRelativePosition(anchorX, anchorY, width, height);
			return true;
		}

		if (mode == InteractionMode.RESIZE_TL || mode == InteractionMode.RESIZE_BR) {
			double denom = startVecX * startVecX + startVecY * startVecY;
			double proj = denom > 1.0 ? ((event.x() - fixedCornerX) * startVecX + (event.y() - fixedCornerY) * startVecY) / denom : 1.0;
			float newScale = clampScale((float) (startScale * proj));
			applyScaledPosition(preview, newScale);
			return true;
		}

		if (mode == InteractionMode.RESIZE_DOUBLE_CLICK) {
			double curDist = Math.hypot(event.x() - anchorCenterX, event.y() - anchorCenterY);
			double deltaDist = curDist - startRadialDist;
			float newScale = clampScale((float) (startScale + deltaDist * 0.014));
			applyScaledPosition(preview, newScale);
			return true;
		}

		return super.mouseDragged(event, dragX, dragY);
	}

	private void applyScaledPosition(List<ItemStack> preview, float newScale) {
		config.scale = newScale;
		ArmorHudRenderer.HudBounds updated = ArmorHudRenderer.visualBounds(config, preview, width, height);
		int desiredX;
		int desiredY;
		if (mode == InteractionMode.RESIZE_TL) {
			desiredX = (int) Math.round(fixedCornerX) - updated.width();
			desiredY = (int) Math.round(fixedCornerY) - updated.height();
		} else if (mode == InteractionMode.RESIZE_BR) {
			desiredX = (int) Math.round(fixedCornerX);
			desiredY = (int) Math.round(fixedCornerY);
		} else {
			desiredX = (int) Math.round(anchorCenterX - updated.width() / 2.0);
			desiredY = (int) Math.round(anchorCenterY - updated.height() / 2.0);
		}
		desiredX = ArmorHudRenderer.clampVisualX(desiredX, updated.width(), width);
		desiredY = ArmorHudRenderer.clampVisualY(desiredY, updated.height(), height);
		int anchorX = desiredX - updated.offsetX();
		int anchorY = ArmorHudRenderer.storedYFromVisualY(config, preview, desiredY - updated.offsetY());
		config.setRelativePosition(anchorX, anchorY, width, height);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (doneButton != null) {
			doneButton.mouseReleased(event);
		}
		if (event.button() == InputCompat.MOUSE_BUTTON_LEFT || event.button() == InputCompat.MOUSE_BUTTON_RIGHT) {
			mode = InteractionMode.NONE;
		}
		return super.mouseReleased(event);
	}

	private static float clampScale(float value) {
		float clamped = Math.max(MIN_SCALE, Math.min(MAX_SCALE, value));
		return Math.round(clamped * 100.0f) / 100.0f;
	}

	private static int MthClamp(int value, int min, int max) {
		return Math.max(min, Math.min(max, value));
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void onClose() {
		applyAndReturn();
		if (minecraft != null) {
			com.astrolddd.vanadium.screen.BaseConfigScreen.openScreen(minecraft, parent);
		}
	}

	private void applyAndReturn() {
		if (onApply != null) {
			onApply.run();
		}
	}
}
