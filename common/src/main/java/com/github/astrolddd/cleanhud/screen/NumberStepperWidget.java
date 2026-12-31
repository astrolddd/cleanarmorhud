package com.github.astrolddd.cleanhud.screen;

import com.astrolddd.vanadium.anim.Anim;
import com.astrolddd.vanadium.draw.Draw;
import com.astrolddd.vanadium.draw.Icons;
import com.astrolddd.vanadium.theme.UiTheme;
import com.astrolddd.vanadium.util.InputCompat;
import com.astrolddd.vanadium.widget.Widget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;

import java.util.function.IntConsumer;

public class NumberStepperWidget extends Widget {
	private final int min;
	private final int max;
	private final int maxDigits;
	private int value;
	private int valueBeforeEdit;
	private String text;
	private boolean selectAll = false;
	private final IntConsumer onChange;
	private float focusProgress = 0.0f;
	private float boxHoverProgress = 0.0f;
	private float upHoverProgress = 0.0f;
	private float downHoverProgress = 0.0f;
	private float blinkTimer = 0.0f;
	private long lastNanos = 0L;

	public NumberStepperWidget(int x, int y, int width, int height, int min, int max, int initialValue, IntConsumer onChange) {
		super(x, y, width, height);
		this.min = min;
		this.max = max;
		this.maxDigits = Math.max(2, String.valueOf(Math.max(Math.abs(min), Math.abs(max))).length());
		this.value = Math.clamp(initialValue, min, max);
		this.valueBeforeEdit = this.value;
		this.text = String.valueOf(this.value);
		this.onChange = onChange;
	}

	@Override
	public boolean isFocusable() {
		return visible && enabled;
	}

	@Override
	public void setFocused(boolean focused) {
		boolean prev = this.focused;
		this.focused = focused;
		if (focused) {
			if (!prev) {
				this.valueBeforeEdit = this.value;
				this.text = String.valueOf(this.value);
				this.selectAll = false;
			}
			this.blinkTimer = 0.0f;
			InputCompat.notifyTextInputFocus(this, true);
		} else {
			this.selectAll = false;
			if (prev) {
				commitText();
				InputCompat.notifyTextInputFocus(this, false);
			}
		}
	}

	public int getValueForTest() {
		return value;
	}

	public int getBoxCenterXForTest() {
		return x + boxWidth() / 2;
	}

	public int getBoxCenterYForTest() {
		return y + height / 2;
	}

	private int arrowColWidth() {
		return 13;
	}

	private int boxWidth() {
		return width - arrowColWidth() - 2;
	}

	@Override
	public void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		if (!visible) return;
		long now = System.nanoTime();
		float dt = lastNanos == 0L ? 0.016f : Math.clamp((now - lastNanos) / 1_000_000_000.0f, 0.001f, 0.1f);
		lastNanos = now;

		updateHover(mouseX, mouseY);
		int boxW = boxWidth();
		int arrowX = x + boxW + 2;
		int arrowW = arrowColWidth();
		int halfH = height / 2;

		boolean overBox = enabled && mouseX >= x && mouseX < x + boxW && mouseY >= y && mouseY < y + height;
		boolean overUp = enabled && mouseX >= arrowX && mouseX < arrowX + arrowW && mouseY >= y && mouseY < y + halfH;
		boolean overDown = enabled && mouseX >= arrowX && mouseX < arrowX + arrowW && mouseY >= y + halfH && mouseY < y + height;

		boxHoverProgress = Anim.damp(boxHoverProgress, overBox ? 1.0f : 0.0f, 16.0f, dt);
		upHoverProgress = Anim.damp(upHoverProgress, overUp ? 1.0f : 0.0f, 16.0f, dt);
		downHoverProgress = Anim.damp(downHoverProgress, overDown ? 1.0f : 0.0f, 16.0f, dt);
		focusProgress = Anim.damp(focusProgress, focused ? 1.0f : 0.0f, 18.0f, dt);
		blinkTimer += dt;

		int boxBg = Anim.lerpColor(UiTheme.CONTROL_BG, UiTheme.CONTROL_HOVER_BG, Math.max(boxHoverProgress * 0.5f, focusProgress));
		int boxBorder = Anim.lerpColor(UiTheme.BTN_BORDER, UiTheme.ACCENT, focusProgress);
		int radius = UiTheme.RADIUS_INPUT;

		Draw.roundedRect(g, x, y, boxW, height, radius, boxBg);
		Draw.roundedOutline(g, x, y, boxW, height, radius, 1, boxBorder);

		Font font = Minecraft.getInstance().font;
		String displayStr = focused ? text : String.valueOf(value);
		var comp = UiTheme.text(displayStr);
		int textW = font.width(comp);
		int textX = x + (boxW - textW) / 2;
		int textY = y + (height - 8) / 2;

		if (focused) {
			InputCompat.updateTextInputArea(x, y, x + boxW, y + height);
		}

		if (focused && selectAll && !displayStr.isEmpty()) {
			g.fill(textX - 1, textY - 1, textX + textW + 1, textY + 8, Anim.withAlpha(UiTheme.ACCENT, 0.30f));
		}

		if (!displayStr.isEmpty()) {
			g.text(font, comp, textX, textY, UiTheme.TEXT_PRIMARY, false);
		}

		if (focused && ((int) (blinkTimer * 2.2f) % 2 == 0)) {
			int cx = displayStr.isEmpty() ? (x + boxW / 2) : (textX + textW + 1);
			g.fill(cx, textY - 1, cx + 1, textY + 8, UiTheme.ACCENT);
		}

		int upBg = Anim.lerpColor(UiTheme.BTN_IDLE, UiTheme.BTN_HOVER, upHoverProgress);
		int downBg = Anim.lerpColor(UiTheme.BTN_IDLE, UiTheme.BTN_HOVER, downHoverProgress);
		int btnH = (height - 1) / 2;

		Draw.roundedRect(g, arrowX, y, arrowW, btnH, 2, upBg);
		Draw.roundedOutline(g, arrowX, y, arrowW, btnH, 2, 1, UiTheme.BTN_BORDER);

		int downY = y + height - btnH;
		Draw.roundedRect(g, arrowX, downY, arrowW, btnH, 2, downBg);
		Draw.roundedOutline(g, arrowX, downY, arrowW, btnH, 2, 1, UiTheme.BTN_BORDER);

		int upIconColor = value < max ? Anim.lerpColor(UiTheme.TEXT_SECONDARY, UiTheme.TEXT_PRIMARY, upHoverProgress) : UiTheme.TEXT_MUTED;
		int downIconColor = value > min ? Anim.lerpColor(UiTheme.TEXT_SECONDARY, UiTheme.TEXT_PRIMARY, downHoverProgress) : UiTheme.TEXT_MUTED;

		Icons.draw(g, Icons.Icon.CHEVRON_UP, arrowX + (arrowW - 7) / 2, y + (btnH - 7) / 2, 7, upIconColor);
		Icons.draw(g, Icons.Icon.CHEVRON_DOWN, arrowX + (arrowW - 7) / 2, downY + (btnH - 7) / 2, 7, downIconColor);
	}

	private void commitText() {
		int nextValue;
		if (text == null || text.isEmpty()) {
			nextValue = min;
		} else {
			try {
				nextValue = Math.clamp(Integer.parseInt(text), min, max);
			} catch (NumberFormatException ignored) {
				nextValue = valueBeforeEdit;
			}
		}
		boolean changed = (nextValue != value);
		value = nextValue;
		text = String.valueOf(value);
		if (changed && onChange != null) {
			onChange.accept(value);
		}
	}

	private void stepValue(int delta) {
		int next = Math.clamp(value + delta, min, max);
		if (next != value || !text.equals(String.valueOf(next))) {
			value = next;
			valueBeforeEdit = value;
			text = String.valueOf(value);
			if (onChange != null) {
				onChange.accept(value);
			}
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (!visible || !enabled) return false;
		if (!isLeftClick(event)) return false;
		return handleMouseClick(event.x(), event.y(), doubleClick);
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (!visible || !enabled || !isLeftClick(button)) return false;
		return handleMouseClick(mouseX, mouseY, false);
	}

	private boolean handleMouseClick(double mouseX, double mouseY, boolean doubleClick) {
		int boxW = boxWidth();
		int arrowX = x + boxW + 2;
		int arrowW = arrowColWidth();
		int halfH = height / 2;

		if (mouseX >= x && mouseX < x + boxW && mouseY >= y && mouseY < y + height) {
			setFocused(true);
			if (doubleClick) {
				selectAll = true;
			} else {
				selectAll = false;
			}
			blinkTimer = 0.0f;
			return true;
		}

		if (mouseX >= arrowX && mouseX < arrowX + arrowW && mouseY >= y && mouseY < y + halfH) {
			setFocused(false);
			stepValue(1);
			return true;
		}

		if (mouseX >= arrowX && mouseX < arrowX + arrowW && mouseY >= y + halfH && mouseY < y + height) {
			setFocused(false);
			stepValue(-1);
			return true;
		}

		if (focused) {
			setFocused(false);
		}
		return false;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		if (!visible || !enabled) return false;
		if (isMouseOver(mouseX, mouseY) && verticalAmount != 0) {
			stepValue(verticalAmount > 0 ? 1 : -1);
			return true;
		}
		return false;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (!visible || !enabled || !focused || event == null) return false;
		if (event.isSelectAll()) {
			selectAll = true;
			blinkTimer = 0.0f;
			return true;
		}
		if (event.isCopy()) {
			copyText();
			return true;
		}
		if (event.isCut()) {
			cutText();
			return true;
		}
		if (event.isPaste()) {
			pasteDigits();
			return true;
		}
		return keyPressed(event.key(), 0, event.modifiers());
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (!visible || !enabled || !focused) return false;
		blinkTimer = 0.0f;
		boolean ctrl = (modifiers & (InputCompat.MOD_CONTROL | InputCompat.MOD_SUPER)) != 0;
		if (ctrl && keyCode == InputCompat.KEY_A) {
			selectAll = true;
			return true;
		}
		if (ctrl && keyCode == InputCompat.KEY_C) {
			copyText();
			return true;
		}
		if (ctrl && keyCode == InputCompat.KEY_X) {
			cutText();
			return true;
		}
		if (ctrl && keyCode == InputCompat.KEY_V) {
			pasteDigits();
			return true;
		}
		if (keyCode == InputCompat.KEY_BACKSPACE || keyCode == InputCompat.KEY_DELETE) {
			if (selectAll) {
				text = "";
				selectAll = false;
				return true;
			}
			if (!text.isEmpty()) {
				text = text.substring(0, text.length() - 1);
				if (!text.isEmpty()) {
					try {
						int parsed = Math.clamp(Integer.parseInt(text), min, max);
						value = parsed;
						if (onChange != null) {
							onChange.accept(value);
						}
					} catch (NumberFormatException ignored) {
					}
				}
			}
			return true;
		}
		if (keyCode == InputCompat.KEY_UP) {
			stepValue(1);
			return true;
		}
		if (keyCode == InputCompat.KEY_DOWN) {
			stepValue(-1);
			return true;
		}
		if (keyCode == InputCompat.KEY_RETURN || keyCode == InputCompat.KEY_NUMPADENTER) {
			setFocused(false);
			return true;
		}
		if (keyCode == InputCompat.KEY_ESCAPE) {
			boolean changed = (value != valueBeforeEdit);
			value = valueBeforeEdit;
			text = String.valueOf(value);
			selectAll = false;
			this.focused = false;
			if (changed && onChange != null) {
				onChange.accept(value);
			}
			InputCompat.notifyTextInputFocus(this, false);
			return true;
		}
		return false;
	}

	private void copyText() {
		if (!text.isEmpty()) {
			InputCompat.setClipboard(text);
		}
	}

	private void cutText() {
		if (!text.isEmpty()) {
			InputCompat.setClipboard(text);
			text = "";
			selectAll = false;
		}
	}

	private void pasteDigits() {
		String clip = InputCompat.getClipboard();
		if (clip == null || clip.isEmpty()) return;
		if (selectAll) {
			text = "";
			selectAll = false;
		}
		for (int i = 0; i < clip.length(); i++) {
			char c = clip.charAt(i);
			if (c >= '0' && c <= '9') {
				charTyped(c, 0);
			}
		}
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (event != null && event.codepoint() <= 0xFFFF) {
			return charTyped((char) event.codepoint(), 0);
		}
		return false;
	}

	@Override
	public boolean charTyped(char codePoint, int modifiers) {
		if (!visible || !enabled || !focused) return false;
		blinkTimer = 0.0f;
		if (codePoint >= '0' && codePoint <= '9') {
			if (selectAll) {
				text = "";
				selectAll = false;
			}
			if (text.length() >= maxDigits) {
				return true;
			}
			String next = text + codePoint;
			try {
				int parsed = Integer.parseInt(next);
				if (parsed <= max) {
					if (parsed >= min) {
						text = String.valueOf(parsed);
						value = parsed;
						if (onChange != null) {
							onChange.accept(value);
						}
					} else {
						text = next;
					}
				}
			} catch (NumberFormatException ignored) {
			}
			return true;
		}
		return true;
	}
}
