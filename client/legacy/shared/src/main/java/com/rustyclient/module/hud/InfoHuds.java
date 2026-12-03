package com.rustyclient.module.hud;

import com.rustyclient.core.Category;
import com.rustyclient.core.HudModule;
import com.rustyclient.core.Theme;
import com.rustyclient.core.setting.BoolSetting;
import com.rustyclient.core.setting.ChoiceSetting;
import com.rustyclient.core.setting.ColorSetting;
import com.rustyclient.core.setting.NumberSetting;
import com.rustyclient.core.setting.TextSetting;
import com.rustyclient.platform.Compat;
import com.rustyclient.platform.LegacyGame;
import com.rustyclient.render.Draw;
import com.rustyclient.render.Fonts;
import com.rustyclient.render.Tex;

import javax.imageio.ImageIO;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class InfoHuds {
	private InfoHuds() {
	}

	abstract static class Panel extends HudModule {
		final BoolSetting background = bool("Draw background", GENERAL, true);
		final BoolSetting shadow = bool("Text shadow", GENERAL, false);
		final ColorSetting textColor = color("Text color", APPEARANCE, 0xFFF2EEEA);
		final ColorSetting accentColor = color("Accent color", APPEARANCE, Theme.DEFAULT_ACCENT);
		final ColorSetting backgroundColor = colorAlpha("Background color", APPEARANCE, 0x8C0F0E0D);

		Panel(String name, String icon, boolean on, double fx, double fy) {
			super(name, icon, Category.HUD, on, fx, fy);
		}

		void panel(Draw d, float w, float h) {
			width = w;
			height = h;
			if (background.on()) {
				d.round(0, 0, w, h, radius(), backgroundColor.argb());
			}
		}

		int accent() {
			return Theme.hudAccent(accentColor.argb());
		}
	}

	public static final class Coordinates extends Panel {
		private static final String SHOWN = "Shown";
		private final BoolSetting showX = bool("Show X", SHOWN, true);
		private final BoolSetting showY = bool("Show Y", SHOWN, true);
		private final BoolSetting showZ = bool("Show Z", SHOWN, true);
		private final BoolSetting facing = bool("Show facing", SHOWN, true);
		private final BoolSetting axis = bool("Show facing axis", SHOWN, false);
		private final BoolSetting yaw = bool("Show yaw and pitch", SHOWN, false);
		private final BoolSetting biome = bool("Show biome", SHOWN, true);
		private final BoolSetting dimension = bool("Show dimension", SHOWN, false);
		private final BoolSetting other = bool("Show other dimension", SHOWN, false);
		private final BoolSetting chunk = bool("Show chunk", SHOWN, false);
		private final BoolSetting labels = bool("Show labels", GENERAL, true);
		private final BoolSetting colon = bool("Colon after labels", GENERAL, false);
		private final BoolSetting axisHints = bool("Axis direction hints", GENERAL, false);
		private final ChoiceSetting layout = choice("Layout", APPEARANCE, "Vertical", "Vertical", "Horizontal", "Compact");
		private final ChoiceSetting decimals = choice("Precision", APPEARANCE, "Whole", "Whole", "One decimal", "Two decimals");
		private final ChoiceSetting labelStyle = choice("Label style", APPEARANCE, "Letters", "Letters", "Words");
		private final NumberSetting textSize = number("Text size", APPEARANCE, 9, 5, 16, 0.5, NumberSetting.decimal(""));
		private final NumberSetting lineSpacing = number("Line spacing", APPEARANCE, 2, 0, 8, 0.5, NumberSetting.decimal(""));
		private final NumberSetting minWidth = number("Minimum width", APPEARANCE, 70, 0, 200, 1, NumberSetting.integer(""));

		public Coordinates() {
			super("Coordinates", "locate-fixed", false, 0.01, 0.13);
			colon.visibleWhen(labels::on);
			labelStyle.visibleWhen(labels::on);
			lineSpacing.visibleWhen(() -> !layout.is("Horizontal"));
			minWidth.visibleWhen(() -> !layout.is("Horizontal"));
			axis.visibleWhen(facing::on);
		}

		private String fmt(double v) {
			if (decimals.is("One decimal")) {
				return String.format(Locale.ROOT, "%.1f", v);
			}
			if (decimals.is("Two decimals")) {
				return String.format(Locale.ROOT, "%.2f", v);
			}
			return String.valueOf((long) Math.floor(v));
		}

		private String label(String letter, String word) {
			if (!labels.on()) {
				return "";
			}
			String l = labelStyle.is("Words") ? word : letter;
			return colon.on() ? l + ":" : l;
		}

		private String hint(char which) {
			if (!axisHints.on() || !Compat.bridge.inWorld()) {
				return "";
			}
			if (Compat.game.facingAxis() == which) {
				return Compat.game.facingStep() > 0 ? " +" : " -";
			}
			return "";
		}

		private List<String[]> rows() {
			boolean inWorld = Compat.bridge.inWorld();
			double[] pos = inWorld ? Compat.bridge.playerPos() : null;
			double x = pos == null ? 0 : pos[0];
			double y = pos == null ? 64 : pos[1];
			double z = pos == null ? 0 : pos[2];
			List<String[]> rows = new ArrayList<>();
			if (layout.is("Compact")) {
				StringBuilder parts = new StringBuilder();
				if (showX.on()) {
					parts.append(fmt(x));
				}
				if (showY.on()) {
					if (parts.length() > 0) {
						parts.append(", ");
					}
					parts.append(fmt(y));
				}
				if (showZ.on()) {
					if (parts.length() > 0) {
						parts.append(", ");
					}
					parts.append(fmt(z));
				}
				if (parts.length() > 0) {
					rows.add(new String[]{label("XYZ", "Position"), parts.toString()});
				}
			} else {
				if (showX.on()) {
					rows.add(new String[]{label("X", "X"), fmt(x) + hint('x')});
				}
				if (showY.on()) {
					rows.add(new String[]{label("Y", "Y"), fmt(y)});
				}
				if (showZ.on()) {
					rows.add(new String[]{label("Z", "Z"), fmt(z) + hint('z')});
				}
			}
			if (facing.on() && inWorld) {
				String text = Compat.game.facingName();
				if (axis.on()) {
					char ax = Compat.game.facingAxis();
					int step = Compat.game.facingStep();
					text += ax == 'x' ? (step > 0 ? " (+X)" : " (-X)") : (step > 0 ? " (+Z)" : " (-Z)");
				}
				rows.add(new String[]{label("F", "Facing"), text});
			}
			if (yaw.on() && inWorld) {
				float heading = ((Compat.game.playerYaw() % 360f) + 360f) % 360f;
				rows.add(new String[]{label("R", "Rotation"), String.format(Locale.ROOT, "%.1f / %.1f", heading, Compat.game.playerPitch())});
			}
			if (biome.on() && inWorld) {
				String b = Compat.game.biomeName();
				rows.add(new String[]{label("B", "Biome"), b == null || b.isEmpty() ? "Unknown" : b});
			}
			if ((dimension.on() || other.on()) && inWorld) {
				String dim = Compat.bridge.dimensionId();
				String path = dim.contains(":") ? dim.substring(dim.indexOf(':') + 1) : dim;
				if (dimension.on()) {
					rows.add(new String[]{label("D", "World"), pretty(path)});
				}
				if (other.on()) {
					if ("the_nether".equals(path)) {
						rows.add(new String[]{label("O", "Overworld"), fmt(x * 8) + ", " + fmt(z * 8)});
					} else if ("overworld".equals(path)) {
						rows.add(new String[]{label("N", "Nether"), fmt(x / 8) + ", " + fmt(z / 8)});
					}
				}
			}
			if (chunk.on() && inWorld) {
				int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
				rows.add(new String[]{label("C", "Chunk"), (bx >> 4) + ", " + (bz >> 4) + "  (" + (bx & 15) + ", " + (bz & 15) + ")"});
			}
			return rows;
		}

		@Override
		public void render(Draw d, boolean editing) {
			List<String[]> rows = rows();
			Fonts.Style st = Fonts.Style.SEMIBOLD;
			float size = textSize.f();
			float pad = 6;
			if (rows.isEmpty()) {
				panel(d, 40, editing ? 14 : 0.1f);
				return;
			}
			if (layout.is("Horizontal")) {
				float w = pad;
				for (String[] r : rows) {
					w += (r[0].isEmpty() ? 0 : d.width(r[0], st, size) + 4) + d.width(r[1], st, size) + 8;
				}
				w = w - 8 + pad;
				float h = size + 8;
				panel(d, w, h);
				float cx = pad;
				for (String[] r : rows) {
					if (!r[0].isEmpty()) {
						d.textShadowed(r[0], cx, h / 2f, st, size, accent(), shadow.on());
						cx += d.width(r[0], st, size) + 4;
					}
					d.textShadowed(r[1], cx, h / 2f, st, size, textColor.argb(), shadow.on());
					cx += d.width(r[1], st, size) + 8;
				}
				return;
			}
			float labelW = 0;
			for (String[] r : rows) {
				labelW = Math.max(labelW, r[0].isEmpty() ? 0 : d.width(r[0], st, size) + 4);
			}
			float lineH = size + lineSpacing.f();
			float valueW = 0;
			for (String[] r : rows) {
				valueW = Math.max(valueW, d.width(r[1], st, size));
			}
			float w = Math.max(minWidth.f(), pad + labelW + valueW + pad);
			float h = rows.size() * lineH - lineSpacing.f() + 8;
			panel(d, w, h);
			float cy = 4 + size / 2f;
			for (String[] r : rows) {
				if (!r[0].isEmpty()) {
					d.textShadowed(r[0], pad, cy, st, size, accent(), shadow.on());
				}
				d.textShadowed(r[1], pad + labelW, cy, st, size, textColor.argb(), shadow.on());
				cy += lineH;
			}
		}

		private static String pretty(String id) {
			StringBuilder out = new StringBuilder();
			for (String part : id.split("_")) {
				if (!part.isEmpty()) {
					out.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1)).append(' ');
				}
			}
			return out.toString().trim();
		}
	}

	public static final class Direction extends Panel {
		private final BoolSetting degrees = bool("Show degrees", GENERAL, true);

		public Direction() {
			super("Direction", "compass", false, 0.5, 0.01);
		}

		@Override
		public void render(Draw d, boolean editing) {
			float yaw = Compat.bridge.inWorld() ? Compat.game.playerYaw() : 0f;
			float heading = ((yaw % 360f) + 540f) % 360f;
			float w = 160, h = degrees.on() ? 26 : 17;
			panel(d, w, h);
			d.scissor(2, 0, w - 4, h);
			float pxPerDeg = 1.3f;
			String[] names = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
			for (int i = -360; i <= 720; i += 15) {
				float diff = i - (heading + 180f);
				float x = w / 2f + diff * pxPerDeg;
				if (x < -10 || x > w + 10) {
					continue;
				}
				int idx = Math.floorMod(i, 360);
				if (idx % 45 == 0) {
					String n = names[(idx / 45) % 8];
					boolean cardinal = n.length() == 1;
					d.textCenter(n, x, 8.5f, Fonts.Style.BOLD, cardinal ? 9 : 7, cardinal ? (n.equals("N") ? accent() : textColor.argb()) : Theme.fade(textColor.argb(), 0.7f));
				} else {
					d.rect(x - 0.5f, 6, 1, 5, Theme.fade(textColor.argb(), 0.4f));
				}
			}
			d.endScissor();
			d.rect(w / 2f - 0.5f, 0, 1, 3, accent());
			if (degrees.on()) {
				String num = String.valueOf(Math.round(heading) % 360);
				d.textCenter(num, w / 2f, 19.5f, Fonts.Style.SEMIBOLD, 7, textColor.argb());
				float right = w / 2f + d.visualWidth(num, Fonts.Style.SEMIBOLD, 7) / 2f;
				d.textMid("\u00b0", right + 0.5f, 19.5f, Fonts.Style.SEMIBOLD, 7, textColor.argb());
			}
		}
	}

	public static final class ArmorStatus extends HudModule {
		private static final String POSITION = "Position";
		private static final String WARNING = "Low durability";
		private static final int SIZE = 22;
		private static final int STEP = 20;
		private static final String WIDGETS = "textures/gui/widgets.png";
		private static final String[] EMPTY = {
			"textures/items/empty_armor_slot_helmet.png",
			"textures/items/empty_armor_slot_chestplate.png",
			"textures/items/empty_armor_slot_leggings.png",
			"textures/items/empty_armor_slot_boots.png"
		};

		private final BoolSetting icons = bool("Empty slot icons", GENERAL, true);
		private final BoolSetting reversed = bool("Reversed order", GENERAL, false);
		private final BoolSetting mainHand = bool("Main hand durability", GENERAL, false);
		private final BoolSetting shadow = bool("Text shadow", GENERAL, true);
		private final ChoiceSetting anchor = choice("Anchor", POSITION, "Hotbar", "Free", "Hotbar", "Top center", "Top", "Center", "Bottom");
		private final ChoiceSetting side = choice("Side", POSITION, "Left", "Left", "Right");
		private final NumberSetting offsetX = number("Offset X", POSITION, 0, -200, 200, 1, NumberSetting.integer(""));
		private final NumberSetting offsetY = number("Offset Y", POSITION, 0, -200, 200, 1, NumberSetting.integer(""));
		private final ChoiceSetting shown = choice("Slots shown", APPEARANCE, "Not empty", "Not empty", "If any present", "Always", "Damaged pieces");
		private final ChoiceSetting style = choice("Slot style", APPEARANCE, "Hotbar", "Hotbar", "Rounded corners", "Rounded", "None");
		private final ChoiceSetting orientation = choice("Orientation", APPEARANCE, "Horizontal", "Horizontal", "Vertical");
		private final ChoiceSetting durability = choice("Durability", APPEARANCE, "Bar", "Bar", "Value", "Percentage");
		private final NumberSetting opacity = number("Slot opacity", APPEARANCE, 1, 0.1, 1, 0.05, NumberSetting.percent());
		private final BoolSetting warning = bool("Warning icon", WARNING, true);
		private final BoolSetting sound = bool("Warning sound", WARNING, true);
		private final NumberSetting minValue = number("Warn at durability", WARNING, 20, 1, 200, 1, NumberSetting.integer(""));
		private final NumberSetting minPercent = number("Warn at percent", WARNING, 0.1, 0.01, 0.5, 0.01, NumberSetting.percent());
		private final NumberSetting bob = number("Warning bobbing", WARNING, 3, 0, 8, 1, NumberSetting.integer(""));
		private final ColorSetting warningColor = color("Warning color", WARNING, 0xFFFF4D4D);
		private final int[] lastDamage = {-1, -1, -1, -1, -1};
		private Object lastMainItem;

		public ArmorStatus() {
			super("Armor Status", "shield", Category.HUD, false, 0.985, 0.975);
			side.visibleWhen(() -> !anchor.is("Free") && !anchor.is("Top center"));
			offsetX.visibleWhen(() -> !anchor.is("Free"));
			offsetY.visibleWhen(() -> !anchor.is("Free"));
			sound.visibleWhen(warning::on);
			minValue.visibleWhen(warning::on);
			minPercent.visibleWhen(warning::on);
			bob.visibleWhen(warning::on);
			warningColor.visibleWhen(warning::on);
			anchor.onChange(() -> {
				if (anchor.is("Free")) {
					fx = 0.985;
					fy = 0.975;
				}
			});
		}

		@Override
		protected boolean usesRadius() {
			return false;
		}

		@Override
		public boolean dimsWithMenu() {
			return true;
		}

		private boolean vertical() {
			return orientation.is("Vertical");
		}

		private boolean low(Object stack) {
			if (Compat.game.isItemEmpty(stack) || !Compat.game.itemDamageable(stack)) {
				return false;
			}
			int damage = Compat.game.itemDamage(stack), max = Compat.game.itemMaxDamage(stack);
			if (max <= 0) {
				return false;
			}
			double left = 1.0 - (double) damage / max;
			return left <= minPercent.v() || max - damage <= minValue.i();
		}

		private List<Object> items(boolean editing) {
			List<Object> all = new ArrayList<>(4);
			Object[] armor = Compat.game.armorStacks();
			boolean any = false;
			for (int i = 0; i < 4; i++) {
				Object s = armor != null && i < armor.length ? armor[i] : null;
				all.add(s);
				any |= !Compat.game.isItemEmpty(s);
			}
			if (editing) {
				String[] samples = {"diamond_helmet", "diamond_chestplate", "diamond_leggings", "diamond_boots"};
				for (int i = 0; i < 4; i++) {
					if (Compat.game.isItemEmpty(all.get(i))) {
						all.set(i, Compat.game.sampleStack(samples[i]));
					}
				}
				return all;
			}
			List<Object> out = new ArrayList<>(4);
			for (int i = 0; i < 4; i++) {
				Object s = all.get(i);
				boolean keep;
				if (shown.is("Always")) {
					keep = true;
				} else if (shown.is("If any present")) {
					keep = any;
				} else if (shown.is("Damaged pieces")) {
					keep = low(s);
				} else {
					keep = !Compat.game.isItemEmpty(s);
				}
				out.add(keep ? s : null);
			}
			return out;
		}

		private List<Integer> order(List<Object> items) {
			List<Integer> slots = new ArrayList<>();
			for (int i = 0; i < items.size(); i++) {
				if (items.get(i) != null || (shown.is("Always") && items.get(i) == null)) {
					if (items.get(i) != null || Compat.bridge.inWorld() && shown.is("Always")) {
						slots.add(i);
					}
				}
			}
			if (reversed.on()) {
				Collections.reverse(slots);
			}
			return slots;
		}

		private List<Integer> visibleSlots(List<Object> items) {
			List<Integer> slots = new ArrayList<>();
			for (int i = 0; i < 4; i++) {
				boolean keep;
				Object s = items.get(i);
				if (shown.is("Always")) {
					keep = Compat.bridge.inWorld() || s != null;
				} else {
					keep = s != null;
				}
				if (keep) {
					slots.add(i);
				}
			}
			if (reversed.on()) {
				Collections.reverse(slots);
			}
			return slots;
		}

		private float extra() {
			float e = 0;
			if (warning.on()) {
				e += 10 + bob.f() / 2f;
			}
			if (!durability.is("Bar")) {
				e += 9;
			}
			return e;
		}

		private boolean extrasBefore() {
			return !anchor.is("Top") && !anchor.is("Top center");
		}

		@Override
		public boolean visibleNow() {
			return !visibleSlots(items(false)).isEmpty();
		}

		@Override
		public void tick() {
			if (!warning.on() || !sound.on() || !Compat.bridge.inWorld()) {
				return;
			}
			Object[] armor = Compat.game.armorStacks();
			boolean play = false;
			for (int i = 0; i < 5; i++) {
				Object now = i < 4 ? (armor != null && i < armor.length ? armor[i] : null) : Compat.game.mainHandStack();
				int dmg = Compat.game.isItemEmpty(now) ? -1 : Compat.game.itemDamage(now);
				int beforeDmg = lastDamage[i];
				lastDamage[i] = dmg;
				boolean switched = i == 4 && now != lastMainItem;
				if (i == 4) {
					lastMainItem = now;
				}
				boolean changed = beforeDmg >= 0 && dmg >= 0 && beforeDmg != dmg && low(now);
				boolean wanted = i < 4 || mainHand.on();
				if (changed && !switched && wanted) {
					play = true;
				}
			}
			if (play) {
				Compat.game.playWarningSound();
			}
		}

		@Override
		public float pixelX() {
			if (anchor.is("Free")) {
				return super.pixelX();
			}
			float gs = Draw.guiScale();
			float guiW = Draw.windowWidth() / gs;
			float w = pixelWidth() / gs;
			boolean left = side.is("Left");
			float ox = offsetX.f();
			float x;
			if (anchor.is("Top center")) {
				x = (guiW - w) / 2f + ox;
			} else if (anchor.is("Hotbar")) {
				x = left ? guiW / 2f - 98 - w - ox : guiW / 2f + 98 + ox;
			} else {
				x = left ? ox : guiW - w - ox;
			}
			return Math.round(x) * gs;
		}

		@Override
		public float pixelY() {
			if (anchor.is("Free")) {
				return super.pixelY();
			}
			float gs = Draw.guiScale();
			float guiH = Draw.windowHeight() / gs;
			float h = pixelHeight() / gs;
			float oy = offsetY.f();
			float y;
			if (anchor.is("Top") || anchor.is("Top center")) {
				y = oy;
			} else if (anchor.is("Center")) {
				y = (guiH - h) / 2f + oy;
			} else {
				y = guiH - h - oy;
			}
			return Math.round(y) * gs;
		}

		@Override
		public void setPixelPosition(float x, float y) {
			if (!anchor.is("Free")) {
				float px = pixelX(), py = pixelY();
				anchor.set("Free");
				super.setPixelPosition(px, py);
			}
			super.setPixelPosition(x, y);
		}

		private String duraText(Object stack) {
			int dmg = Compat.game.itemDamage(stack), max = Compat.game.itemMaxDamage(stack);
			int left = max - dmg;
			if (durability.is("Percentage")) {
				if (dmg == 0 || max <= 0) {
					return "";
				}
				return (int) Math.floor(left * 100.0 / max) + "%";
			}
			return String.valueOf(left);
		}

		@Override
		public void render(Draw d, boolean editing) {
			List<Object> items = items(editing);
			List<Integer> slots = visibleSlots(items);
			int n = Math.max(1, slots.size());
			int length = SIZE + (n - 1) * STEP;
			float ex = extra();
			boolean vertical = vertical();
			float textW = 0;
			if (vertical && !durability.is("Bar")) {
				textW = d.width("100%", Fonts.Style.SEMIBOLD, 9) + 2;
			}
			float sideExtra = vertical ? Math.max(warning.on() ? 10 : 0, textW) + (warning.on() && textW > 0 ? 10 : 0) : 0;
			width = vertical ? SIZE + sideExtra : length;
			height = vertical ? length : SIZE + ex;
			if (slots.isEmpty()) {
				return;
			}
			boolean extrasLeft = vertical && fx > 0.5 && anchor.is("Free") || vertical && !anchor.is("Free") && side.is("Right");
			float bx = vertical && extrasLeft ? sideExtra : 0;
			float by = !vertical && extrasBefore() ? ex : 0;
			drawSlots(d, bx, by, slots.size(), vertical);
			for (int i = 0; i < slots.size(); i++) {
				int index = slots.get(i);
				Object stack = items.get(index);
				float x = bx + (vertical ? 0 : STEP * i);
				float y = by + (vertical ? STEP * i : 0);
				if (Compat.game.isItemEmpty(stack)) {
					if (icons.on()) {
						d.resourceRegion(EMPTY[index], 16, 16, 0, 0, 16, 16, x + 3, y + 3, 16, 16, 0xFFFFFFFF);
					}
					continue;
				}
				d.item(stack, x + 3, y + 3, 16, durability.is("Bar"));
				float bobOffset = bob.f() <= 0 ? 0 : (float) Math.sin(System.currentTimeMillis() / 160.0 + i) * bob.f() / 2f;
				int barColor = 0xFF000000 | Compat.game.itemBarColor(stack);
				boolean damageable = Compat.game.itemDamageable(stack);
				if (!vertical) {
					float cy = extrasBefore() ? y : y + SIZE;
					if (!durability.is("Bar") && damageable) {
						String t = duraText(stack);
						float ty = extrasBefore() ? cy - 4.5f : cy + 4.5f;
						centeredText(d, t, x + SIZE / 2f, ty, barColor);
						cy = extrasBefore() ? cy - 9 : cy + 9;
					}
					if (warning.on() && low(stack)) {
						float wy = extrasBefore() ? cy - 5 + bobOffset : cy + 5 + bobOffset;
						d.icon("triangle-alert", x + SIZE / 2f, wy, 8, warningColor.argb());
					}
				} else {
					float cx = extrasLeft ? x : x + SIZE;
					float mid = y + SIZE / 2f;
					if (!durability.is("Bar") && damageable) {
						String t = duraText(stack);
						float tw = d.width(t, Fonts.Style.SEMIBOLD, 9);
						float tx = extrasLeft ? cx - tw - 1 : cx + 1;
						d.textShadowed(t, tx, mid, Fonts.Style.SEMIBOLD, 9, barColor, shadow.on());
						cx = extrasLeft ? cx - textW : cx + textW;
					}
					if (warning.on() && low(stack)) {
						float wx = extrasLeft ? cx - 5 : cx + 5;
						d.icon("triangle-alert", wx, mid + bobOffset, 8, warningColor.argb());
					}
				}
			}
		}

		private void centeredText(Draw d, String text, float cx, float cy, int color) {
			if (text.isEmpty()) {
				return;
			}
			float w = d.visualWidth(text, Fonts.Style.SEMIBOLD, 9);
			d.textShadowed(text, cx - w / 2f, cy, Fonts.Style.SEMIBOLD, 9, color, shadow.on());
		}

		private void drawSlots(Draw d, float x, float y, int count, boolean vertical) {
			if (style.is("None")) {
				return;
			}
			int textureWidth = SIZE + (count - 1) * STEP;
			int color = Theme.withAlpha(0xFFFFFFFF, Math.round(opacity.f() * 255));
			if (style.is("Rounded") && count > 1) {
				for (int i = 0; i < count; i++) {
					float sx = vertical ? x : x + i * STEP;
					float sy = vertical ? y + i * STEP : y;
					d.resourceRegion(WIDGETS, 256, 256, 0, 0, 11, SIZE, sx, sy, 11, SIZE, color, vertical);
					d.resourceRegion(WIDGETS, 256, 256, 171, 0, 11, SIZE, sx + (vertical ? 0 : 11), sy + (vertical ? 11 : 0), 11, SIZE, color, vertical);
				}
				return;
			}
			d.resourceRegion(WIDGETS, 256, 256, 0, 0, textureWidth - 3, SIZE, x, y, textureWidth - 3, SIZE, color, vertical);
			if (vertical) {
				d.resourceRegion(WIDGETS, 256, 256, 179, 0, 3, SIZE, x, y + textureWidth - 3, 3, SIZE, color, true);
			} else {
				d.resourceRegion(WIDGETS, 256, 256, 179, 0, 3, SIZE, x + textureWidth - 3, y, 3, SIZE, color, false);
			}
		}

		public void drawHands() {
			if (!enabled() || !Compat.bridge.inWorld() || (durability.is("Bar") && !warning.on())) {
				return;
			}
			Object main = Compat.game.mainHandStack();
			if (!mainHand.on() || Compat.game.isItemEmpty(main) || !Compat.game.itemDamageable(main) || durability.is("Bar")) {
				return;
			}
			float gs = Draw.guiScale();
			float guiW = Draw.windowWidth() / gs;
			float guiH = Draw.windowHeight() / gs;
			float x = guiW / 2f - 91 + Compat.game.selectedHotbarSlot() * 20 + SIZE / 2f;
			float y = guiH - SIZE - 1;
			String t = duraText(main);
			if (t.isEmpty()) {
				return;
			}
			Draw d = new Draw(gs);
			try {
				d.hudText(true);
				float tx = x - d.width(t, Fonts.Style.SEMIBOLD, 9) / 2f;
				int col = 0xFF000000 | Compat.game.itemBarColor(main);
				d.textShadowed(t, tx + 1, y + 4, Fonts.Style.SEMIBOLD, 9, 0xFF000000, false);
				d.textShadowed(t, tx - 1, y + 4, Fonts.Style.SEMIBOLD, 9, 0xFF000000, false);
				d.textShadowed(t, tx, y + 5, Fonts.Style.SEMIBOLD, 9, 0xFF000000, false);
				d.textShadowed(t, tx, y + 3, Fonts.Style.SEMIBOLD, 9, 0xFF000000, false);
				d.textShadowed(t, tx, y + 4, Fonts.Style.SEMIBOLD, 9, col, false);
			} finally {
				d.end();
			}
		}
	}

	public static final class PotionHud extends Panel {
		private static final String INVENTORY = "textures/gui/container/inventory.png";
		private final BoolSetting icons = bool("Show icons", GENERAL, true);
		private final BoolSetting hideVanilla = bool("Hide vanilla effects", GENERAL, true);
		private final BoolSetting blink = bool("Blink when ending", GENERAL, true);

		public PotionHud() {
			super("Potion HUD", "flask-conical", false, 0.01, 0.42);
			background.set(false);
		}

		public boolean hidesVanilla() {
			return enabled() && hideVanilla.on();
		}

		@Override
		public void render(Draw d, boolean editing) {
			List<LegacyGame.PotionEntry> list = Compat.game.activePotions(editing);
			float row = 22;
			float w = 110;
			for (LegacyGame.PotionEntry e : list) {
				w = Math.max(w, 26 + d.width(e.name, Fonts.Style.SEMIBOLD, 9) + 8);
			}
			if (list.isEmpty()) {
				panel(d, w, 0.1f);
				return;
			}
			panel(d, w, list.size() * row);
			float y = 0;
			for (LegacyGame.PotionEntry e : list) {
				boolean ending = e.duration >= 0 && e.duration < 200;
				float a = 1f;
				if (blink.on() && ending) {
					a = 0.45f + 0.55f * (float) Math.abs(Math.sin(System.currentTimeMillis() / 250.0));
				}
				float prev = d.alpha();
				d.alpha(prev * a);
				if (icons.on() && e.hasIcon && e.iconIndex >= 0) {
					int u = (e.iconIndex % 8) * 18;
					int v = 198 + (e.iconIndex / 8) * 18;
					d.resourceRegion(INVENTORY, 256, 256, u, v, 18, 18, 3, y + 2, 18, 18, 0xFFFFFFFF);
				}
				float tx = icons.on() ? 26 : 5;
				d.textShadowed(e.name, tx, y + 7, Fonts.Style.SEMIBOLD, 9, e.beneficial ? textColor.argb() : 0xFFF07E7E, shadow.on());
				d.textShadowed(time(e.duration), tx, y + 16, Fonts.Style.MEDIUM, 7, Theme.fade(textColor.argb(), 0.75f), shadow.on());
				d.alpha(prev);
				y += row;
			}
		}

		private String time(int duration) {
			if (duration < 0) {
				return "**:**";
			}
			int s = duration / 20;
			return String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60);
		}
	}

	public static final class ItemCounter extends Panel {
		private final BoolSetting arrows = bool("Arrows", GENERAL, true);
		private final BoolSetting pearls = bool("Ender pearls", GENERAL, true);
		private final BoolSetting gapples = bool("Golden apples", GENERAL, false);
		private final BoolSetting hideZero = bool("Hide empty", GENERAL, true);

		public ItemCounter() {
			super("Item Counter", "package", false, 0.99, 0.7);
			background.set(false);
		}

		@Override
		public void render(Draw d, boolean editing) {
			List<Object[]> rows = new ArrayList<>();
			if (arrows.on()) {
				rows.add(new Object[]{Compat.game.sampleStack("arrow"), Compat.game.countInventoryItem("arrow")});
			}
			if (pearls.on()) {
				rows.add(new Object[]{Compat.game.sampleStack("ender_pearl"), Compat.game.countInventoryItem("ender_pearl")});
			}
			if (gapples.on()) {
				rows.add(new Object[]{Compat.game.sampleStack("golden_apple"), Compat.game.countInventoryItem("golden_apple")});
			}
			if (hideZero.on() && !editing) {
				for (int i = rows.size() - 1; i >= 0; i--) {
					if ((Integer) rows.get(i)[1] == 0) {
						rows.remove(i);
					}
				}
			}
			float row = 18;
			panel(d, 48, Math.max(row, rows.size() * row));
			float y = 1;
			for (Object[] r : rows) {
				d.item(r[0], 2, y, 16, false);
				d.textShadowed(String.valueOf(r[1]), 22, y + 8.5f, Fonts.Style.SEMIBOLD, 9, textColor.argb(), shadow.on());
				y += row;
			}
		}
	}

	public static final class PackDisplay extends Panel {
		private static final String LIST = "Pack list";
		private final BoolSetting icons = bool("Show pack icons", GENERAL, true);
		private final BoolSetting names = bool("Show pack names", GENERAL, true);
		private final BoolSetting descriptions = bool("Show descriptions", GENERAL, false);
		private final BoolSetting header = bool("Show header", GENERAL, false);
		private final BoolSetting count = bool("Show pack count", GENERAL, true);
		private final BoolSetting colors = bool("Keep pack text colors", GENERAL, false);
		private final BoolSetting showDefault = bool("Show Default when empty", GENERAL, true);
		private final BoolSetting samples = bool("Show sample packs in editor", LIST, true);
		private final ChoiceSetting order = choice("Order", LIST, "Highest first", "Highest first", "Lowest first");
		private final NumberSetting max = number("Packs shown", LIST, 3, 1, 12, 1, NumberSetting.integer(""));
		private final NumberSetting maxName = number("Max name length", LIST, 32, 6, 64, 1, NumberSetting.integer(""));
		private final TextSetting title = text("Header text", LIST, "Resource Packs", 32);
		private final ChoiceSetting layout = choice("Layout", APPEARANCE, "Vertical", "Vertical", "Horizontal");
		private final ChoiceSetting align = choice("Alignment", APPEARANCE, "Left", "Left", "Right");
		private final NumberSetting iconSize = number("Icon size", APPEARANCE, 14, 8, 40, 1, NumberSetting.integer(""));
		private final NumberSetting textSize = number("Name size", APPEARANCE, 8.5, 5, 16, 0.5, NumberSetting.decimal(""));
		private final NumberSetting descSize = number("Description size", APPEARANCE, 7, 5, 14, 0.5, NumberSetting.decimal(""));
		private final NumberSetting spacing = number("Row spacing", APPEARANCE, 2, 0, 10, 0.5, NumberSetting.decimal(""));
		private final NumberSetting padding = number("Padding", APPEARANCE, 4, 0, 12, 0.5, NumberSetting.decimal(""));
		private final BoolSetting iconFrame = bool("Icon frame", APPEARANCE, false);
		private final ColorSetting frameColor = colorAlpha("Icon frame color", APPEARANCE, 0x60FFFFFF);
		private final ColorSetting descColor = colorAlpha("Description color", APPEARANCE, 0xB0F2EEEA);
		private final Map<String, Tex> cache = new HashMap<>();
		private final Set<String> failed = new HashSet<>();
		private Tex unknown;

		public PackDisplay() {
			super("Pack Display", "layers", false, 0.01, 0.9);
			descSize.visibleWhen(descriptions::on);
			descColor.visibleWhen(descriptions::on);
			title.visibleWhen(header::on);
			count.visibleWhen(header::on);
			iconSize.visibleWhen(icons::on);
			iconFrame.visibleWhen(icons::on);
			frameColor.visibleWhen(() -> icons.on() && iconFrame.on());
			textSize.visibleWhen(names::on);
			maxName.visibleWhen(() -> names.on() || descriptions.on());
			colors.visibleWhen(names::on);
		}

		private List<LegacyGame.PackEntry> entries(boolean editing) {
			List<LegacyGame.PackEntry> raw = Compat.game.activePacks();
			List<LegacyGame.PackEntry> list = new ArrayList<>();
			LegacyGame.PackEntry vanilla = null;
			for (LegacyGame.PackEntry p : raw) {
				if (p.vanilla) {
					vanilla = p;
					continue;
				}
				list.add(new LegacyGame.PackEntry(p.id, p.title, firstLine(p.description), p.icon, false));
			}
			if (order.is("Highest first")) {
				Collections.reverse(list);
			}
			if (list.isEmpty() && editing && samples.on()) {
				list.add(new LegacyGame.PackEntry("sample_a", "Faithful 32x", "A sample pack", null, false));
				list.add(new LegacyGame.PackEntry("sample_b", "Low Fire", "Lower fire overlay", null, false));
			}
			if (list.isEmpty() && showDefault.on()) {
				String description = vanilla == null ? "" : firstLine(vanilla.description);
				list.add(new LegacyGame.PackEntry("vanilla", "Default", description, vanilla == null ? null : vanilla.icon, true));
			}
			while (list.size() > max.i()) {
				list.remove(list.size() - 1);
			}
			return list;
		}

		private static String firstLine(String text) {
			if (text == null) {
				return "";
			}
			int nl = text.indexOf('\n');
			return (nl >= 0 ? text.substring(0, nl) : text).trim();
		}

		private String clip(String text) {
			if (text == null) {
				return "";
			}
			int limit = maxName.i();
			return text.length() > limit ? text.substring(0, Math.max(1, limit - 3)).trim() + "..." : text;
		}

		private static String strip(String text) {
			return text == null ? "" : text.replaceAll("\u00a7.", "");
		}

		private Tex icon(LegacyGame.PackEntry e) {
			if (e.icon == null) {
				return unknown();
			}
			Tex tex = cache.get(e.id);
			if (tex != null) {
				return tex;
			}
			if (failed.contains(e.id)) {
				return unknown();
			}
			try {
				tex = Tex.rgba(e.icon);
				cache.put(e.id, tex);
				return tex;
			} catch (Exception ignored) {
				failed.add(e.id);
				return unknown();
			}
		}

		private Tex unknown() {
			if (unknown == null) {
				try (InputStream in = Compat.game.openResource("textures/misc/unknown_pack.png")) {
					if (in != null) {
						unknown = Tex.rgba(ImageIO.read(in));
					}
				} catch (Exception ignored) {
				}
			}
			return unknown;
		}

		private void release(List<LegacyGame.PackEntry> shown) {
			Set<String> keep = new HashSet<>();
			for (LegacyGame.PackEntry e : shown) {
				keep.add(e.id);
			}
			cache.entrySet().removeIf(entry -> {
				if (keep.contains(entry.getKey())) {
					return false;
				}
				entry.getValue().close();
				return true;
			});
			failed.retainAll(keep);
		}

		private float nameWidth(Draw d, LegacyGame.PackEntry e) {
			if (!names.on()) {
				return 0;
			}
			if (colors.on()) {
				return Draw.vanillaWidth(clip(e.title), textSize.f());
			}
			return d.width(strip(clip(e.title)), Fonts.Style.SEMIBOLD, textSize.f());
		}

		private float descWidth(Draw d, LegacyGame.PackEntry e) {
			if (!descriptions.on() || e.description.isEmpty()) {
				return 0;
			}
			return d.width(strip(clip(e.description)), Fonts.Style.MEDIUM, descSize.f());
		}

		private float iconSpace() {
			return icons.on() ? iconSize.f() : 0;
		}

		private float textGap() {
			return icons.on() && (names.on() || descriptions.on()) ? 5 : 0;
		}

		private float cellWidth(Draw d, LegacyGame.PackEntry e) {
			return iconSpace() + textGap() + Math.max(nameWidth(d, e), descWidth(d, e));
		}

		private float textHeight() {
			float h = names.on() ? textSize.f() : 0;
			if (descriptions.on()) {
				h += (names.on() ? 1.5f : 0) + descSize.f();
			}
			return h;
		}

		private String headerText(int n) {
			String t = title.get().trim().isEmpty() ? "Resource Packs" : title.get();
			return count.on() ? t + " (" + n + ")" : t;
		}

		@Override
		public void render(Draw d, boolean editing) {
			List<LegacyGame.PackEntry> list = entries(editing);
			release(list);
			float pad = background.on() ? padding.f() : 0;
			float rowH = Math.max(iconSpace(), textHeight());
			float headerH = header.on() ? 12 : 0;
			String head = headerText(list.size());
			float headW = header.on() ? d.width(head, Fonts.Style.BOLD, 8.5f) : 0;
			boolean horizontal = layout.is("Horizontal");
			boolean right = align.is("Right");
			float gapX = Math.max(6, spacing.f() * 3);
			float inner = 0;
			for (LegacyGame.PackEntry e : list) {
				float cw = cellWidth(d, e);
				inner = horizontal ? inner + cw : Math.max(inner, cw);
			}
			if (horizontal) {
				inner += Math.max(0, list.size() - 1) * gapX;
			}
			float w = Math.max(20, Math.max(inner, headW) + pad * 2);
			float body = horizontal ? rowH : list.size() * rowH + Math.max(0, list.size() - 1) * spacing.f();
			float h = Math.max(4, pad * 2 + headerH + body);
			panel(d, w, h);
			if (header.on()) {
				float hx = right ? w - pad - headW : pad;
				d.textShadowed(head, hx, pad + 4.5f, Fonts.Style.BOLD, 8.5f, accent(), shadow.on());
			}
			float x = right && horizontal ? w - pad - inner : pad;
			float y = pad + headerH;
			for (LegacyGame.PackEntry e : list) {
				float cw = cellWidth(d, e);
				float cx = horizontal ? x : (right ? w - pad - cw : pad);
				drawEntry(d, e, cx, y, rowH, cw, right);
				if (horizontal) {
					x += cw + gapX;
				} else {
					y += rowH + spacing.f();
				}
			}
		}

		private void drawEntry(Draw d, LegacyGame.PackEntry e, float x, float y, float rowH, float cellW, boolean right) {
			float is = iconSpace(), gap = textGap();
			float ix = right ? x + cellW - is : x;
			if (is > 0) {
				float iy = y + (rowH - is) / 2f;
				if (iconFrame.on()) {
					d.ring(ix - 1, iy - 1, is + 2, is + 2, Math.min(radius(), is / 4f), 1, frameColor.argb());
				}
				d.image(icon(e), ix, iy, is, is, 0xFFFFFFFF);
			}
			float textRight = x + cellW - is - gap;
			float tx = right ? x : x + is + gap;
			float ty = y + (rowH - textHeight()) / 2f;
			float ts = textSize.f(), ds = descSize.f();
			if (names.on()) {
				float nx = right ? textRight - nameWidth(d, e) : tx;
				if (colors.on()) {
					d.styledText(clip(e.title), nx, ty + ts / 2f, Fonts.Style.SEMIBOLD, ts, textColor.argb(), shadow.on());
				} else {
					d.textShadowed(strip(clip(e.title)), nx, ty + ts / 2f, Fonts.Style.SEMIBOLD, ts, textColor.argb(), shadow.on());
				}
				ty += ts + 1.5f;
			}
			if (descriptions.on() && !e.description.isEmpty()) {
				float dx = right ? textRight - descWidth(d, e) : tx;
				d.textShadowed(strip(clip(e.description)), dx, ty + ds / 2f, Fonts.Style.MEDIUM, ds, descColor.argb(), shadow.on());
			}
		}
	}
}
