package com.rustyclient.module.hud;

import com.rustyclient.core.Category;
import com.rustyclient.core.Module;
import com.rustyclient.core.Modules;
import com.rustyclient.core.setting.BoolSetting;
import com.rustyclient.core.setting.ChoiceSetting;
import com.rustyclient.core.setting.ColorSetting;
import com.rustyclient.core.setting.NumberSetting;
import com.rustyclient.platform.Compat;
import com.rustyclient.render.Draw;
import com.rustyclient.render.Tex;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.List;
import java.util.Locale;

public final class Saturation extends Module {
	private static final String ICONS = "textures/gui/icons.png";
	private static final String TOOLTIP = "Tooltip";
	private static final String PREVIEW = "Preview";

	private final BoolSetting saturationOverlay = bool("Saturation overlay", GENERAL, true);
	private final BoolSetting exhaustionOverlay = bool("Exhaustion bar", GENERAL, false);
	private final BoolSetting hungerPreview = bool("Hunger restore preview", GENERAL, true);
	private final BoolSetting saturationPreview = bool("Saturation restore preview", GENERAL, true);
	private final BoolSetting healthPreview = bool("Health restore preview", GENERAL, true);
	private final BoolSetting tooltip = bool("Food values in tooltip", GENERAL, true);
	private final BoolSetting debug = bool("Hunger info in debug screen", GENERAL, true);
	private final BoolSetting estimate = bool("Estimate exhaustion on servers", GENERAL, true);

	private final BoolSetting tooltipSaturation = bool("Show saturation in tooltip", TOOLTIP, true);
	private final BoolSetting tooltipShift = bool("Only while Shift is held", TOOLTIP, false);
	private final ChoiceSetting hungerUnit = choice("Hunger shown as", TOOLTIP, "Bars", "Bars", "Points");

	private final BoolSetting flash = bool("Flash previews", PREVIEW, true);
	private final NumberSetting previewAlpha = number("Preview opacity", PREVIEW, 0.7, 0.2, 1, 0.05, NumberSetting.percent());

	private final ChoiceSetting style = choice("Saturation style", APPEARANCE, "Inner outline", "Inner outline", "Outer outline", "Tint");
	private final ColorSetting color = colorAlpha("Saturation color", APPEARANCE, 0xFFFFD43B);
	private final ChoiceSetting exhaustionStyle = choice("Exhaustion bar style", APPEARANCE, "Thin line", "Thin line", "Behind icons");
	private final ColorSetting exhaustionColor = colorAlpha("Exhaustion bar color", APPEARANCE, 0xB0FFFFFF);

	private Tex overlay;
	private String overlayKey = "";
	private int overlayW;
	private int overlayH;
	private int margin;
	private long checked;

	private float estimated;
	private int lastFood = -1;
	private float lastSaturation = -1;
	private float lastHealth = -1;
	private double lastX;
	private double lastY;
	private double lastZ;
	private boolean wasOnGround = true;
	private boolean wasInWorld;

	public Saturation() {
		super("Saturation", "drumstick", Category.HUD, false);
		tooltipSaturation.visibleWhen(tooltip::on);
		tooltipShift.visibleWhen(tooltip::on);
		hungerUnit.visibleWhen(tooltip::on);
		exhaustionColor.visibleWhen(exhaustionOverlay::on);
		exhaustionStyle.visibleWhen(exhaustionOverlay::on);
		flash.visibleWhen(this::previews);
		previewAlpha.visibleWhen(this::previews);
	}

	private boolean previews() {
		return hungerPreview.on() || saturationPreview.on() || healthPreview.on();
	}

	public static Saturation active() {
		Saturation s = Modules.get(Saturation.class);
		return s != null && s.enabled() ? s : null;
	}

	@Override
	public void tick() {
		if (!Compat.bridge.inWorld()) {
			wasInWorld = false;
			return;
		}
		double[] pos = Compat.bridge.playerPos();
		if (pos == null) {
			return;
		}
		int f = Compat.game.foodLevel();
		float s = Compat.game.saturationLevel();
		float health = Compat.game.playerHealth();
		boolean ground = Compat.game.isOnGround();
		if (!wasInWorld) {
			wasInWorld = true;
			estimated = 0;
			lastFood = f;
			lastSaturation = s;
			lastHealth = health;
			lastX = pos[0];
			lastY = pos[1];
			lastZ = pos[2];
			wasOnGround = ground;
			return;
		}
		double dx = pos[0] - lastX, dy = pos[1] - lastY, dz = pos[2] - lastZ;
		lastX = pos[0];
		lastY = pos[1];
		lastZ = pos[2];
		if (Compat.game.isInvulnerable() || Compat.game.isRiding()) {
			wasOnGround = ground;
			return;
		}
		double flat = Math.sqrt(dx * dx + dz * dz);
		if (flat < 2) {
			if (Compat.game.isUnderWater() || Compat.game.isInWater()) {
				estimated += (float) (0.01 * Math.sqrt(dx * dx + dy * dy + dz * dz));
			} else if (ground && Compat.game.isPlayerSprinting()) {
				estimated += (float) (0.1 * flat);
			}
		}
		if (wasOnGround && !ground && dy > 0 && Compat.game.keyBindingDown("jump")) {
			estimated += Compat.game.isPlayerSprinting() ? 0.2f : 0.05f;
		}
		wasOnGround = ground;
		if (Compat.game.hasHungerEffect()) {
			estimated += 0.005f * (Compat.game.hungerEffectAmplifier() + 1);
		}
		if (health > lastHealth && !Compat.game.hasRegenEffect() && lastFood >= 18) {
			estimated += (health - lastHealth) * 6f;
		} else if (health < lastHealth) {
			estimated += 0.1f;
		}
		lastHealth = health;
		if (f < lastFood || s < lastSaturation - 0.01f) {
			estimated = estimated >= 4f ? estimated - 4f : 0f;
		}
		lastFood = f;
		lastSaturation = s;
		estimated = Math.max(0f, Math.min(4f, estimated));
	}

	public void onAttack() {
		if (enabled()) {
			estimated = Math.min(4f, estimated + 0.1f);
		}
	}

	public float exhaustion() {
		if (!Compat.bridge.inWorld()) {
			return -1;
		}
		if (Compat.game.hasExactExhaustion()) {
			return Compat.game.exhaustionLevel();
		}
		return estimate.on() ? estimated : -1;
	}

	public String debugLine() {
		if (!enabled() || !debug.on() || !Compat.bridge.inWorld()) {
			return null;
		}
		float ex = exhaustion();
		String exh = ex < 0 ? "unknown" : String.format(Locale.ROOT, "%.2f / 4.00", ex) + (Compat.game.hasExactExhaustion() ? "" : " (estimated)");
		return String.format(Locale.ROOT, "Hunger: %d / 20  Saturation: %.2f  Exhaustion: %s", Compat.game.foodLevel(), Compat.game.saturationLevel(), exh);
	}

	private float flashAlpha() {
		float base = previewAlpha.f();
		if (!flash.on()) {
			return base;
		}
		double wave = 0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 180.0);
		return base * (float) (0.25 + 0.75 * wave);
	}

	private static int alpha(int argb, float a) {
		int value = Math.round((argb >>> 24) * Math.max(0f, Math.min(1f, a)));
		return (value << 24) | (argb & 0xFFFFFF);
	}

	public void drawUnderlay() {
		if (exhaustionStyle.is("Behind icons")) {
			exhaustionBar();
		}
	}

	private void exhaustionBar() {
		if (!enabled() || !exhaustionOverlay.on() || !Compat.game.canShowFoodBar()) {
			return;
		}
		float ex = exhaustion();
		if (ex <= 0f) {
			return;
		}
		float gs = Draw.guiScale();
		float guiW = Draw.windowWidth() / gs;
		float guiH = Draw.windowHeight() / gs;
		float right = guiW / 2f + 91;
		float top = guiH - 39;
		float w = Math.min(1f, ex / 4f) * 81f;
		Draw d = new Draw(gs);
		try {
			if (exhaustionStyle.is("Behind icons")) {
				d.rect(right - w, top, w, 9, exhaustionColor.argb());
			} else {
				float line = Math.max(0.5f, Math.round(gs / 2f) / gs);
				d.rect(right - w, top + 9 - line, w, line, exhaustionColor.argb());
			}
		} finally {
			d.end();
		}
	}

	public void drawFoodAndHealth() {
		if (!enabled() || !Compat.game.canShowFoodBar()) {
			return;
		}
		if (exhaustionStyle.is("Thin line")) {
			exhaustionBar();
		}
		int food = Compat.game.foodLevel();
		float saturation = Compat.game.saturationLevel();
		float[] held = previews() ? Compat.game.heldFoodValues() : null;
		int newFood = food;
		float newSaturation = saturation;
		if (held != null) {
			newFood = Math.min(20, food + Math.round(held[0]));
			newSaturation = Math.min(newFood, saturation + held[1]);
		}
		float gs = Draw.guiScale();
		float guiW = Draw.windowWidth() / gs;
		float guiH = Draw.windowHeight() / gs;
		float right = guiW / 2f + 91;
		float left = guiW / 2f - 91;
		float top = guiH - 39;
		float flashing = flashAlpha();
		boolean hungry = Compat.game.hasHungerEffect();
		Tex tex = (saturationOverlay.on() && saturation > 0f) || (held != null && saturationPreview.on() && newSaturation > saturation) ? texture() : null;
		Draw d = new Draw(gs);
		try {
			if (held != null && hungerPreview.on() && newFood > food) {
				int c = alpha(0xFFFFFFFF, flashing);
				for (int i = 0; i < 10; i++) {
					int lo = i * 2 + 1;
					if (newFood < lo || food >= lo + 1) {
						continue;
					}
					boolean full = newFood >= lo + 1;
					int u = full ? (hungry ? 88 : 52) : (hungry ? 97 : 61);
					d.resourceRegion(ICONS, 256, 256, u, 27, 9, 9, right - i * 8 - 9, top, 9, 9, c);
				}
			}
			boolean drawCurrent = saturationOverlay.on() && saturation > 0f;
			boolean drawPreview = held != null && saturationPreview.on() && newSaturation > saturation;
			if (tex != null && (drawCurrent || drawPreview)) {
				for (int i = 0; i < 10; i++) {
					float current = Math.max(0f, Math.min(2f, saturation - i * 2));
					float next = Math.max(0f, Math.min(2f, newSaturation - i * 2));
					float x = right - i * 8 - 9;
					if (drawCurrent && current > 0f) {
						outline(d, tex, x, top, current / 2f, color.argb());
					}
					if (drawPreview && next > current) {
						outline(d, tex, x, top, next / 2f, alpha(color.argb(), flashing));
					}
				}
			}
			if (held != null && healthPreview.on()) {
				float health = Compat.game.playerHealth();
				float max = Compat.game.playerMaxHealth();
				if (health < max) {
					float ex = Math.max(0f, exhaustion());
					float gain = regen(newFood, newSaturation, ex, max - health);
					int now = (int) Math.ceil(health);
					int after = (int) Math.ceil(Math.min(max, health + gain));
					if (after > now) {
						float absorption = Compat.game.playerAbsorption();
						int rows = (int) Math.ceil((Math.max(max, health) + (float) Math.ceil(absorption)) / 2f / 10f);
						int rowH = Math.max(10 - (rows - 2), 3);
						int v = Compat.game.hardcore() ? 45 : 0;
						int c = alpha(0xFFFFFFFF, flashing);
						int hearts = (int) Math.ceil(max / 2f);
						for (int j = 0; j < hearts; j++) {
							int cur = Math.max(0, Math.min(2, now - j * 2));
							int next = Math.max(0, Math.min(2, after - j * 2));
							if (next <= cur) {
								continue;
							}
							int u = next == 2 ? 52 : 61;
							d.resourceRegion(ICONS, 256, 256, u, v, 9, 9, left + (j % 10) * 8, top - (j / 10) * rowH, 9, 9, c);
						}
					}
				}
			}
		} finally {
			d.end();
		}
	}

	private void outline(Draw d, Tex tex, float x, float y, float fraction, int argb) {
		float steps = Math.max(0.25f, (float) Math.ceil(fraction * 4f) / 4f);
		float texel = 9f / overlayW;
		int full = overlayW + margin * 2;
		int show = Math.max(1, Math.round(full * steps));
		int u = full - show;
		float ox = x - margin * texel + u * texel;
		float oy = y - margin * texel;
		d.region(tex, ox, oy, show * texel, (overlayH + margin * 2) * texel, u, 0, show, overlayH + margin * 2, argb);
	}

	private static float regen(int food, float saturation, float exhaustion, float missing) {
		float gain = 0f;
		int guard = 0;
		while (food >= 18 && gain < missing && guard++ < 2000) {
			while (exhaustion > 4f) {
				exhaustion -= 4f;
				if (saturation > 0f) {
					saturation = Math.max(saturation - 1f, 0f);
				} else {
					food = Math.max(food - 1, 0);
				}
			}
			if (food >= 20 && saturation > 0f) {
				float f = Math.min(saturation, 6f);
				gain += f / 6f;
				exhaustion += f;
			} else if (food >= 18) {
				gain += 1f;
				exhaustion += 6f;
			}
		}
		return Math.min(gain, missing);
	}

	private Tex texture() {
		long now = System.currentTimeMillis();
		String wanted = style.get();
		if (overlay != null && now - checked < 2000 && overlayKey.endsWith("|" + wanted)) {
			return overlay;
		}
		checked = now;
		try {
			String packKey = Compat.game.resourcePackKey(ICONS);
			String key = (packKey == null ? "" : packKey) + "|" + wanted;
			if (overlay != null && key.equals(overlayKey)) {
				return overlay;
			}
			BufferedImage sheet;
			try (InputStream in = Compat.game.openResource(ICONS)) {
				if (in == null) {
					return overlay;
				}
				sheet = ImageIO.read(in);
			}
			if (sheet == null || sheet.getWidth() < 256 || sheet.getHeight() < 256) {
				return overlay;
			}
			int scale = Math.max(1, sheet.getWidth() / 256);
			int w = 9 * scale;
			int h = 9 * scale;
			int fullX = 52 * scale, fullY = 27 * scale;
			int emptyX = 16 * scale, emptyY = 27 * scale;
			boolean[] filled = new boolean[w * h];
			boolean[] solid = new boolean[w * h];
			for (int y = 0; y < h; y++) {
				for (int x = 0; x < w; x++) {
					boolean on = (sheet.getRGB(fullX + x, fullY + y) >>> 24) > 16;
					filled[y * w + x] = on;
					if (!on) {
						on = (sheet.getRGB(emptyX + x, emptyY + y) >>> 24) > 16;
					}
					solid[y * w + x] = on;
				}
			}
			int m = wanted.equals("Outer outline") ? Math.max(1, w / 9) : 0;
			int tw = w + m * 2, th = h + m * 2;
			float[] coverage = new float[tw * th];
			for (int y = 0; y < th; y++) {
				for (int x = 0; x < tw; x++) {
					int sx = x - m, sy = y - m;
					boolean inside = sx >= 0 && sy >= 0 && sx < w && sy < h && solid[sy * w + sx];
					float value = 0f;
					if (wanted.equals("Outer outline")) {
						value = !inside && near(solid, w, h, sx, sy, m) ? 1f : 0f;
					} else if (wanted.equals("Tint")) {
						value = sx >= 0 && sy >= 0 && sx < w && sy < h && filled[sy * w + sx] ? 0.55f : 0f;
					} else if (inside && edge(solid, w, h, sx, sy)) {
						value = 1f;
					}
					coverage[y * tw + x] = value;
				}
			}
			if (overlay != null) {
				overlay.close();
			}
			overlay = Tex.alpha("saturation", tw, th, coverage);
			overlayW = w;
			overlayH = h;
			margin = m;
			overlayKey = key;
		} catch (Exception ignored) {
		}
		return overlay;
	}

	private static boolean solidAt(boolean[] solid, int w, int h, int x, int y) {
		return x >= 0 && y >= 0 && x < w && y < h && solid[y * w + x];
	}

	private static boolean edge(boolean[] solid, int w, int h, int x, int y) {
		return !solidAt(solid, w, h, x - 1, y) || !solidAt(solid, w, h, x + 1, y) || !solidAt(solid, w, h, x, y - 1) || !solidAt(solid, w, h, x, y + 1);
	}

	private static boolean near(boolean[] solid, int w, int h, int x, int y, int reach) {
		for (int dy = -reach; dy <= reach; dy++) {
			for (int dx = -reach; dx <= reach; dx++) {
				if (solidAt(solid, w, h, x + dx, y + dy)) {
					return true;
				}
			}
		}
		return false;
	}

	public void addTooltip(float[] foodValues, List<String> lines) {
		if (!enabled() || !tooltip.on() || foodValues == null || lines == null) {
			return;
		}
		if (tooltipShift.on() && !Compat.hasShiftDown()) {
			return;
		}
		int heal = Math.round(foodValues[0]);
		float sat = foodValues[1];
		String hunger = hungerUnit.is("Points") ? "+" + heal + " hunger" : "+" + number(heal / 2f) + " hunger bars";
		String line = "\u00a76" + hunger;
		if (tooltipSaturation.on()) {
			line += "\u00a7e  +" + number(sat) + " saturation";
		}
		lines.add(Math.min(1, lines.size()), line);
	}

	private static String number(float value) {
		if (Math.abs(value - Math.round(value)) < 0.05f) {
			return String.valueOf(Math.round(value));
		}
		return String.format(Locale.ROOT, "%.1f", value);
	}
}
