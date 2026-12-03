package com.rustyclient.module.hud;

import com.rustyclient.core.Category;
import com.rustyclient.core.HudModule;
import com.rustyclient.core.Theme;
import com.rustyclient.core.setting.BoolSetting;
import com.rustyclient.core.setting.ChoiceSetting;
import com.rustyclient.core.setting.ColorSetting;
import com.rustyclient.core.setting.NumberSetting;
import com.rustyclient.platform.Compat;
import com.rustyclient.render.Draw;
import com.rustyclient.render.Fonts;

public final class InventoryView extends HudModule {
	private static final String TEXTURE = "textures/gui/container/inventory.png";
	private static final String SLOTS = "Slots";
	private static final String COUNT = "Item count";
	private static final int COLS = 9;
	private static final int ROWS = 3;

	private final BoolSetting showCount = bool("Show item count", GENERAL, true);
	private final BoolSetting showDurability = bool("Show durability bars", GENERAL, true);
	private final BoolSetting showHotbar = bool("Show hotbar row", GENERAL, false);
	private final BoolSetting hideEmpty = bool("Hide when inventory is empty", GENERAL, false);
	private final BoolSetting samples = bool("Show samples in editor", GENERAL, true);
	private final ChoiceSetting style = choice("Style", APPEARANCE, "Inventory texture", "Inventory texture", "Slots only", "Rusty", "Items only");
	private final NumberSetting opacity = number("Opacity", APPEARANCE, 1, 0.1, 1, 0.05, NumberSetting.percent());
	private final ColorSetting backgroundColor = colorAlpha("Background color", APPEARANCE, 0x8C0F0E0D);
	private final ColorSetting slotColor = colorAlpha("Slot color", SLOTS, 0x50FFFFFF);
	private final ColorSetting filledColor = colorAlpha("Filled slot color", SLOTS, 0x50FFFFFF);
	private final BoolSetting emptySlots = bool("Show empty slots", SLOTS, true);
	private final NumberSetting slotSpacing = number("Slot spacing", SLOTS, 2, 0, 8, 0.5, NumberSetting.decimal(""));
	private final NumberSetting slotRadius = number("Slot border radius", SLOTS, 2, 0, 8, 0.5, NumberSetting.decimal("px"));
	private final NumberSetting padding = number("Padding", SLOTS, 3, 0, 10, 0.5, NumberSetting.decimal(""));
	private final ColorSetting countColor = color("Count color", COUNT, 0xFFFFFFFF);
	private final BoolSetting countShadow = bool("Count shadow", COUNT, true);
	private final BoolSetting hideSingle = bool("Hide count of 1", COUNT, true);

	public InventoryView() {
		super("Inventory View", "backpack", Category.HUD, false, 0.99, 0.5);
		backgroundColor.visibleWhen(this::rusty);
		slotColor.visibleWhen(this::custom);
		filledColor.visibleWhen(this::custom);
		emptySlots.visibleWhen(this::custom);
		slotSpacing.visibleWhen(this::custom);
		slotRadius.visibleWhen(this::custom);
		padding.visibleWhen(this::rusty);
		opacity.visibleWhen(() -> !custom());
		countColor.visibleWhen(showCount::on);
		countShadow.visibleWhen(showCount::on);
		hideSingle.visibleWhen(showCount::on);
	}

	private boolean rusty() {
		return style.is("Rusty");
	}

	private boolean custom() {
		return style.is("Rusty") || style.is("Items only");
	}

	@Override
	protected boolean usesRadius() {
		return rusty();
	}

	private Object[] stacks(boolean editing) {
		int rows = showHotbar.on() ? ROWS + 1 : ROWS;
		Object[] out = new Object[rows * COLS];
		Object[] main = Compat.game.mainInventoryStacks();
		boolean any = false;
		if (main != null) {
			for (int i = 0; i < out.length && i < main.length; i++) {
				out[i] = main[i];
				if (!Compat.game.isItemEmpty(main[i])) {
					any = true;
				}
			}
		}
		if (!any && editing && samples.on()) {
			out[0] = Compat.game.sampleStack("ender_pearl");
			out[1] = Compat.game.sampleStack("golden_apple");
			out[2] = Compat.game.sampleStack("cobblestone");
			out[4] = Compat.game.sampleStack("diamond_pickaxe");
			out[9] = Compat.game.sampleStack("arrow");
			out[13] = Compat.game.sampleStack("cooked_beef");
			out[17] = Compat.game.sampleStack("water_bucket");
			out[20] = Compat.game.sampleStack("oak_log");
		}
		return out;
	}

	@Override
	public boolean visibleNow() {
		if (!hideEmpty.on()) {
			return true;
		}
		for (Object s : stacks(false)) {
			if (!Compat.game.isItemEmpty(s)) {
				return true;
			}
		}
		return false;
	}

	@Override
	public void render(Draw d, boolean editing) {
		Object[] items = stacks(editing);
		int rows = items.length / COLS;
		if (custom()) {
			renderCustom(d, items, rows);
		} else {
			renderTexture(d, items, rows, style.is("Inventory texture"));
		}
	}

	private void renderTexture(Draw d, Object[] items, int rows, boolean panel) {
		int tint = Theme.withAlpha(0xFFFFFFFF, Math.round(opacity.f() * 255));
		float ox = panel ? 7 : 0;
		float oy = panel ? 7 : 0;
		float gridH = ROWS * 18 + (rows > ROWS ? 22 : 0);
		if (panel) {
			width = 176;
			height = 7 + gridH + 7;
			d.resourceRegion(TEXTURE, 256, 256, 0, 0, 176, 7, 0, 0, 176, 7, tint);
			d.resourceRegion(TEXTURE, 256, 256, 0, 83, 176, ROWS * 18, 0, 7, 176, ROWS * 18, tint);
			if (rows > ROWS) {
				d.resourceRegion(TEXTURE, 256, 256, 0, 137, 176, 22, 0, 7 + ROWS * 18, 176, 22, tint);
			}
			d.resourceRegion(TEXTURE, 256, 256, 0, 159, 176, 7, 0, height - 7, 176, 7, tint);
		} else {
			width = COLS * 18;
			height = gridH;
			d.resourceRegion(TEXTURE, 256, 256, 7, 83, COLS * 18, ROWS * 18, 0, 0, COLS * 18, ROWS * 18, tint);
			if (rows > ROWS) {
				d.resourceRegion(TEXTURE, 256, 256, 7, 141, COLS * 18, 18, 0, ROWS * 18 + 4, COLS * 18, 18, tint);
			}
		}
		for (int i = 0; i < items.length; i++) {
			int col = i % COLS, row = i / COLS;
			float x = ox + col * 18 + 1;
			float y = oy + row * 18 + 1 + (row >= ROWS ? 4 : 0);
			drawStack(d, items[i], x, y);
		}
	}

	private void renderCustom(Draw d, Object[] items, int rows) {
		boolean back = rusty();
		float pad = back ? padding.f() : 0;
		float gap = slotSpacing.f();
		float cell = 18;
		float hotbarGap = rows > ROWS ? gap + 3 : 0;
		width = pad * 2 + COLS * cell + (COLS - 1) * gap;
		height = pad * 2 + rows * cell + (rows - 1) * gap + hotbarGap;
		if (back) {
			d.round(0, 0, width, height, radius(), backgroundColor.argb());
		}
		float r = Math.min(slotRadius.f(), cell / 2f);
		for (int i = 0; i < items.length; i++) {
			int col = i % COLS, row = i / COLS;
			float x = pad + col * (cell + gap);
			float y = pad + row * (cell + gap) + (row >= ROWS ? hotbarGap : 0);
			Object s = items[i];
			boolean empty = Compat.game.isItemEmpty(s);
			if (emptySlots.on() || !empty) {
				int c = empty ? slotColor.argb() : filledColor.argb();
				if ((c >>> 24) != 0) {
					d.round(x, y, cell, cell, r, c);
				}
			}
			drawStack(d, s, x + 1, y + 1);
		}
	}

	private void drawStack(Draw d, Object s, float x, float y) {
		if (Compat.game.isItemEmpty(s)) {
			return;
		}
		d.item(s, x, y, 16, false);
		if (showDurability.on() && Compat.game.itemDamageable(s)) {
			int dmg = Compat.game.itemDamage(s);
			int max = Compat.game.itemMaxDamage(s);
			if (dmg > 0 && max > 0) {
				int w = Math.round(13f - dmg * 13f / max);
				float bx = x + 2, by = y + 13;
				d.rect(bx, by, 13, 2, 0xFF000000);
				d.rect(bx, by, Math.max(0, w), 1, Compat.game.itemBarColor(s) | 0xFF000000);
			}
		}
		int count = Compat.game.itemCount(s);
		if (showCount.on() && (count > 1 || !hideSingle.on())) {
			String text = String.valueOf(count);
			float w = d.width(text, Fonts.Style.SEMIBOLD, 9);
			d.textShadowed(text, x + 17 - w, y + 12.5f, Fonts.Style.SEMIBOLD, 9, countColor.argb(), countShadow.on());
		}
	}
}
