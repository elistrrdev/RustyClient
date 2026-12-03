package com.rustyclient.module.visual;

import com.rustyclient.core.Category;
import com.rustyclient.core.Module;
import com.rustyclient.core.Modules;
import com.rustyclient.core.Theme;
import com.rustyclient.core.setting.BoolSetting;
import com.rustyclient.core.setting.ChoiceSetting;
import com.rustyclient.core.setting.ColorSetting;
import com.rustyclient.core.setting.KeySetting;
import com.rustyclient.core.setting.NumberSetting;
import com.rustyclient.module.ClientSettings;
import com.rustyclient.platform.Compat;
import com.rustyclient.render.Draw;

public final class Visuals {
	private Visuals() {
	}

	public static final class Crosshair extends Module {
		public final ChoiceSetting shape = choice("Shape", APPEARANCE, "Cross", "Cross", "Dot", "Circle", "Square", "Arrow");
		public final NumberSetting size = number("Size", APPEARANCE, 5, 1, 15, 0.5, NumberSetting.decimal("px"));
		public final NumberSetting gap = number("Gap", APPEARANCE, 2, 0, 10, 0.5, NumberSetting.decimal("px"));
		public final NumberSetting thickness = number("Thickness", APPEARANCE, 1, 0.5, 4, 0.5, NumberSetting.decimal("px"));
		public final ColorSetting color = colorAlpha("Color", APPEARANCE, 0xFFFFFFFF);
		public final BoolSetting outline = bool("Outline", GENERAL, true);
		public final BoolSetting dot = bool("Center dot", GENERAL, false);
		public final BoolSetting targetColor = bool("Highlight on entity", GENERAL, true);
		public final BoolSetting thirdPerson = bool("Show in third person", GENERAL, false);

		public Crosshair() {
			super("Crosshair", "focus", Category.VISUAL, false);
		}

		public void draw(Draw d, float cx, float cy) {
			int c = color.argb();
			if (targetColor.on() && Compat.game.isCrosshairOverEntity()) {
				c = Theme.withAlpha(0xFFEF5B52, c >>> 24);
			}
			float s = size.f(), g = gap.f(), t = thickness.f();
			int o = Theme.withAlpha(0xFF000000, Math.round((c >>> 24) * 0.75f));
			float ol = outline.on() ? Math.max(0.5f, 1f / d.s) : 0;
			String sh = shape.get();
			if ("Dot".equals(sh)) {
				if (ol > 0) {
					d.circle(cx, cy, s / 2f + ol, o);
				}
				d.circle(cx, cy, s / 2f, c);
			} else if ("Circle".equals(sh)) {
				if (ol > 0) {
					d.ring(cx - s - ol, cy - s - ol, (s + ol) * 2, (s + ol) * 2, s + ol, t + ol * 2, o);
				}
				d.ring(cx - s, cy - s, s * 2, s * 2, s, t, c);
			} else if ("Square".equals(sh)) {
				if (ol > 0) {
					d.ring(cx - s - ol, cy - s - ol, (s + ol) * 2, (s + ol) * 2, 0, t + ol * 2, o);
				}
				d.ring(cx - s, cy - s, s * 2, s * 2, 0, t, c);
			} else if ("Arrow".equals(sh)) {
				for (int i = 0; i < Math.round(s * 2); i++) {
					float k = i / 2f;
					d.rect(cx - k - t / 2f, cy + k, t, t, c);
					d.rect(cx + k - t / 2f, cy + k, t, t, c);
				}
			} else {
				float[][] arms = {{cx - t / 2f, cy - g - s, t, s}, {cx - t / 2f, cy + g, t, s}, {cx - g - s, cy - t / 2f, s, t}, {cx + g, cy - t / 2f, s, t}};
				if (ol > 0) {
					for (float[] a : arms) {
						d.rect(a[0] - ol, a[1] - ol, a[2] + ol * 2, a[3] + ol * 2, o);
					}
				}
				for (float[] a : arms) {
					d.rect(a[0], a[1], a[2], a[3], c);
				}
			}
			if (dot.on() && !shape.is("Dot")) {
				d.circle(cx, cy, Math.max(0.6f, t * 0.6f), c);
			}
		}

		public boolean shouldDraw() {
			if (!Compat.bridge.inWorld()) {
				return false;
			}
			return Compat.game.thirdPersonView() == 0 || thirdPerson.on();
		}
	}

	public static final class BlockOverlay extends Module {
		public final ColorSetting outlineColor = colorAlpha("Outline color", APPEARANCE, 0xCC1AB0DD);
		public final NumberSetting width = number("Outline width", APPEARANCE, 2.5, 1, 8, 0.5, NumberSetting.decimal("px"));
		public final BoolSetting fill = bool("Fill block", GENERAL, true);
		public final ColorSetting fillColor = colorAlpha("Fill color", APPEARANCE, 0x261AB0DD);
		public final BoolSetting outline = bool("Draw outline", GENERAL, true);

		public BlockOverlay() {
			super("Block Overlay", "box", Category.VISUAL, false);
		}

		@Override
		protected boolean hasToggleKey() {
			return true;
		}

		public int outline() {
			int c = outlineColor.argb();
			return (c & 0xFFFFFF) == (Theme.DEFAULT_ACCENT & 0xFFFFFF) ? Theme.withAlpha(Theme.accent(), c >>> 24) : c;
		}

		public int fill() {
			int c = fillColor.argb();
			return (c & 0xFFFFFF) == (Theme.DEFAULT_ACCENT & 0xFFFFFF) ? Theme.withAlpha(Theme.accent(), c >>> 24) : c;
		}
	}

	public static final class MotionBlur extends Module {
		public final NumberSetting strength = number("Strength", APPEARANCE, 5, 1, 10, 1, NumberSetting.integer(""));

		public MotionBlur() {
			super("Motion Blur", "wind", Category.VISUAL, false);
		}

		@Override
		protected boolean hasToggleKey() {
			return true;
		}

		public static int level() {
			MotionBlur m = Modules.get(MotionBlur.class);
			return m != null && m.enabled() && Compat.bridge.inWorld() ? Math.max(1, Math.min(10, m.strength.i())) : 0;
		}
	}

	public static final class Fullbright extends Module {
		public final NumberSetting strength = number("Strength", APPEARANCE, 1, 0.1, 1, 0.05, NumberSetting.percent());

		public Fullbright() {
			super("Fullbright", "sun", Category.VISUAL, false);
		}

		@Override
		protected boolean hasToggleKey() {
			return true;
		}

		public static float strength() {
			Fullbright m = Modules.get(Fullbright.class);
			return m != null && m.enabled() ? m.strength.f() : 0f;
		}
	}

	public static final class Zoom extends Module {
		public final KeySetting key = key("Zoom key", GENERAL, "key.keyboard.c");
		public final NumberSetting factor = number("Zoom factor", APPEARANCE, 4, 1.5, 20, 0.5, NumberSetting.decimal("x"));
		public final BoolSetting smooth = bool("Smooth zoom", GENERAL, true);
		public final NumberSetting speed = number("Zoom speed", APPEARANCE, 12, 2, 40, 1, NumberSetting.integer(""));
		public final BoolSetting scroll = bool("Scroll to adjust", GENERAL, true);
		public final BoolSetting cinematic = bool("Smooth camera while zoomed", GENERAL, false);
		public final BoolSetting reduceSensitivity = bool("Lower sensitivity", GENERAL, true);
		private boolean active;
		private double extra = 1;
		private float current = 1f;
		private long last = System.nanoTime();
		private boolean savedSmooth;

		public Zoom() {
			super("Zoom", "zoom-in", Category.VISUAL, false);
			speed.visibleWhen(smooth::on);
		}

		@Override
		protected boolean hasToggleKey() {
			return false;
		}

		public boolean active() {
			return enabled() && active;
		}

		@Override
		public void alwaysTick() {
			boolean down = enabled() && !Compat.bridge.isScreenOpen() && Compat.isKeyDown(key.get());
			if (down != active) {
				active = down;
				if (down) {
					extra = 1;
					savedSmooth = Compat.game.smoothCamera();
					if (cinematic.on()) {
						Compat.game.setSmoothCamera(true);
					}
				} else if (cinematic.on()) {
					Compat.game.setSmoothCamera(savedSmooth);
				}
			}
		}

		public float fovDivisor() {
			long now = System.nanoTime();
			float dt = Math.min(0.1f, (now - last) / 1e9f);
			last = now;
			float target = active() ? (float) Math.max(1, factor.v() * extra) : 1f;
			if (smooth.on()) {
				double from = Math.log(Math.max(1e-3, current));
				double to = Math.log(target);
				double next = from + (to - from) * (1.0 - Math.exp(-dt * speed.f()));
				current = (float) Math.exp(next);
				if (Math.abs(next - to) < 0.002) {
					current = target;
				}
			} else {
				current = target;
			}
			return current;
		}

		public boolean scroll(double amount) {
			if (!active() || !scroll.on() || amount == 0) {
				return false;
			}
			extra = Math.max(0.25, Math.min(8, extra * (amount > 0 ? 1.15 : 1 / 1.15)));
			return true;
		}

		public double sensitivityScale() {
			return active() && reduceSensitivity.on() ? 1.0 / Math.max(1, current) : 1.0;
		}
	}

	public static final class Freelook extends Module {
		public final KeySetting key = key("Freelook key", GENERAL, "key.keyboard.left.alt");
		public final ChoiceSetting mode = choice("Mode", GENERAL, "Hold", "Hold", "Toggle");
		public final BoolSetting invertX = bool("Invert X", GENERAL, false);
		public final BoolSetting invertY = bool("Invert Y", GENERAL, false);
		public final BoolSetting perspectiveStops = bool("Perspective key ends freelook", GENERAL, true);
		public final BoolSetting screenStops = bool("End when a screen opens", GENERAL, true);
		public final NumberSetting speed = number("Freelook speed", APPEARANCE, 1, 0.2, 2, 0.05, NumberSetting.percent());
		public final ChoiceSetting perspective = choice("Camera", APPEARANCE, "Third person back", "Third person back", "Third person front", "First person", "Keep current");
		public final NumberSetting pitchLimit = number("Pitch limit", APPEARANCE, 90, 30, 90, 1, NumberSetting.integer("\u00b0"));
		private boolean active;
		private boolean keyWas;
		private int previous = -1;
		public float yaw;
		public float pitch;

		public Freelook() {
			super("Freelook", "eye", Category.VISUAL, false);
		}

		public static Freelook look() {
			Freelook f = Modules.get(Freelook.class);
			return f != null && f.active() ? f : null;
		}

		@Override
		protected boolean hasToggleKey() {
			return false;
		}

		public boolean active() {
			return enabled() && active && Compat.bridge.inWorld();
		}

		@Override
		public void alwaysTick() {
			boolean blocked = Compat.bridge.isScreenOpen();
			boolean down = enabled() && !blocked && Compat.isKeyDown(key.get());
			boolean next = active;
			if (mode.is("Hold")) {
				next = down || (blocked && !screenStops.on() && active);
			} else if (down && !keyWas) {
				next = !active;
			}
			keyWas = down;
			if (!enabled() || !Compat.bridge.inWorld() || Compat.bridge.playerDead() || (blocked && screenStops.on())) {
				next = false;
			}
			if (next != active) {
				if (next) {
					start();
				} else {
					stop();
				}
			}
		}

		private void start() {
			if (!Compat.bridge.inWorld()) {
				return;
			}
			active = true;
			yaw = Compat.game.playerYaw();
			pitch = Compat.game.playerPitch();
			previous = Compat.game.thirdPersonView();
			int wanted;
			String p = perspective.get();
			if ("Third person front".equals(p)) {
				wanted = 2;
			} else if ("First person".equals(p)) {
				wanted = 0;
			} else if ("Keep current".equals(p)) {
				wanted = previous;
			} else {
				wanted = previous == 0 ? 1 : previous;
			}
			if (wanted != previous) {
				Compat.game.setThirdPersonView(wanted);
			}
		}

		public void stop() {
			if (!active) {
				return;
			}
			active = false;
			if (previous >= 0) {
				Compat.game.setThirdPersonView(previous);
				previous = -1;
			}
		}

		public boolean perspectiveEnds() {
			return perspectiveStops.on();
		}

		@Override
		protected void onDisable() {
			stop();
		}

		public void turn(double dx, double dy) {
			double k = 0.15 * speed.v();
			yaw += (float) ((invertX.on() ? -dx : dx) * k);
			pitch += (float) ((invertY.on() ? -dy : dy) * k);
			float limit = pitchLimit.f();
			pitch = Math.max(-limit, Math.min(limit, pitch));
		}

		public boolean mirrored() {
			return Compat.game.thirdPersonView() == 2;
		}
	}

	public static final class LoadingScreen extends Module {
		private final ColorSetting background = color("Background color", APPEARANCE, 0xFF000000);

		public LoadingScreen() {
			super("Dark Loading Screen", "loader-circle", Category.VISUAL, false);
		}

		@Override
		protected String legacyId() {
			return "black_loading_screen";
		}

		public static Integer color() {
			LoadingScreen l = Modules.get(LoadingScreen.class);
			return l != null && l.enabled() ? l.background.argb() | 0xFF000000 : null;
		}
	}

	public static final class Nametags extends Module {
		public final BoolSetting own = bool("Show own nametag", GENERAL, true);
		public final BoolSetting background = bool("Draw background", GENERAL, true);
		public final BoolSetting shadow = bool("Text shadow", GENERAL, false);
		public final NumberSetting opacity = number("Background opacity", APPEARANCE, 0.25, 0, 1, 0.05, NumberSetting.percent());
		public final NumberSetting size = number("Nametag scale", APPEARANCE, 1, 0.5, 2, 0.05, NumberSetting.times());
		public final ChoiceSetting font = choice("Font", "Text", "Global", "Global", "Vanilla", "Rusty Client");
		public final ChoiceSetting weight = choice("Font weight", "Text", "SemiBold", "Medium", "SemiBold", "Bold");

		public Nametags() {
			super("Nametags", "tag", Category.VISUAL, false);
			weight.visibleWhen(() -> !vanillaFont());
		}

		public boolean vanillaFont() {
			if (font.is("Vanilla")) {
				return true;
			}
			if (font.is("Rusty Client")) {
				return false;
			}
			ClientSettings settings = ClientSettings.get();
			return settings == null || settings.hudFont.is("Vanilla");
		}

		@Override
		protected boolean hasToggleKey() {
			return true;
		}

		public static Nametags active() {
			Nametags tags = Modules.get(Nametags.class);
			return tags != null && tags.enabled() ? tags : null;
		}
	}

	public static final class HitColor extends Module {
		public final ColorSetting color = color("Hit color", APPEARANCE, 0xFFFF0000);
		public final NumberSetting intensity = number("Intensity", APPEARANCE, 0.3, 0, 1, 0.05, NumberSetting.percent());

		public HitColor() {
			super("Hit Color", "sword", Category.VISUAL, false);
		}

		public static HitColor active() {
			HitColor h = Modules.get(HitColor.class);
			return h != null && h.enabled() ? h : null;
		}
	}

	public static final class DamageTint extends Module {
		public final NumberSetting threshold = number("Start below health", APPEARANCE, 10, 2, 20, 1, NumberSetting.integer(" hp"));
		public final NumberSetting strength = number("Strength", APPEARANCE, 0.6, 0.1, 1, 0.05, NumberSetting.percent());
		public final ColorSetting color = color("Tint color", APPEARANCE, 0xFFC0262D);
		public final BoolSetting pulse = bool("Pulse at low health", GENERAL, true);

		public DamageTint() {
			super("Damage Tint", "heart-crack", Category.VISUAL, false);
		}

		public void draw(Draw d, int w, int h) {
			if (!Compat.bridge.inWorld() || Compat.game.isPlayerCreative() || Compat.game.isPlayerSpectator()) {
				return;
			}
			float hp = Compat.game.playerHealth();
			float max = threshold.f();
			if (hp >= max) {
				return;
			}
			float f = (1f - hp / max) * strength.f();
			if (pulse.on() && hp <= 6) {
				f *= 0.8f + 0.2f * (float) Math.sin(System.currentTimeMillis() / 180.0);
			}
			final int edge = Theme.withAlpha(color.argb(), Math.round(Math.min(1f, f) * 200));
			float band = Math.min(w, h) * 0.22f;
			d.gradientV(0, 0, w, band, edge, edge & 0xFFFFFF);
			d.gradientV(0, h - band, w, band, edge & 0xFFFFFF, edge);
			d.pixelColumnGradients(0, 0, band, h, p -> {
				int a = Math.round((edge >>> 24) * (1f - p / 1000f));
				int c = Theme.withAlpha(edge, a);
				return new int[]{c, c};
			});
			d.pixelColumnGradients(w - band, 0, band, h, p -> {
				int a = Math.round((edge >>> 24) * (p / 1000f));
				int c = Theme.withAlpha(edge, a);
				return new int[]{c, c};
			});
		}
	}

	public static final class Particles extends Module {
		private static final String COLORS = "Colors";
		private static final String OTHER = "Other particles";

		public final BoolSetting alwaysCrits = bool("Always show crits", GENERAL, true);
		public final BoolSetting alwaysSharpness = bool("Always show magic crits", GENERAL, false);
		public final BoolSetting onPlayers = bool("Show on players", GENERAL, true);
		public final BoolSetting onMobs = bool("Show on mobs", GENERAL, true);
		public final NumberSetting multiplier = number("Crit multiplier", APPEARANCE, 2, 1, 10, 1, NumberSetting.integer("x"));
		public final NumberSetting magicMultiplier = number("Magic crit multiplier", APPEARANCE, 1, 1, 10, 1, NumberSetting.integer("x"));
		public final NumberSetting duration = number("Burst length", APPEARANCE, 3, 1, 20, 1, v -> Math.round(v) == 1 ? "1 tick" : Math.round(v) + " ticks");
		public final NumberSetting critSize = number("Crit size", APPEARANCE, 1, 0.25, 3, 0.05, NumberSetting.percent());
		public final BoolSetting customCrit = bool("Custom crit color", COLORS, false);
		public final ColorSetting critColor = color("Crit color", COLORS, Theme.DEFAULT_ACCENT);
		public final BoolSetting customMagic = bool("Custom magic crit color", COLORS, false);
		public final ColorSetting magicColor = color("Magic crit color", COLORS, 0xFFA855F7);
		public final BoolSetting shading = bool("Keep vanilla shading", COLORS, true);
		public final BoolSetting hearts = bool("Show heart particles", OTHER, true);
		public final BoolSetting angry = bool("Show angry villager particles", OTHER, true);

		public Particles() {
			super("Particles", "sparkles", Category.VISUAL, false);
			critColor.visibleWhen(customCrit::on);
			magicColor.visibleWhen(customMagic::on);
			shading.visibleWhen(() -> customCrit.on() || customMagic.on());
		}

		public static Particles active() {
			Particles p = Modules.get(Particles.class);
			return p != null && p.enabled() ? p : null;
		}
	}

	public static final class CustomHand extends Module {
		public final NumberSetting x = number("Horizontal offset", APPEARANCE, 0, -1, 1, 0.02, NumberSetting.decimal(""));
		public final NumberSetting y = number("Vertical offset", APPEARANCE, 0, -1, 1, 0.02, NumberSetting.decimal(""));
		public final NumberSetting z = number("Depth offset", APPEARANCE, 0, -1, 1, 0.02, NumberSetting.decimal(""));
		public final NumberSetting scale = number("Item scale", APPEARANCE, 1, 0.3, 1.5, 0.05, NumberSetting.times());

		public CustomHand() {
			super("Custom Hand", "hand", Category.VISUAL, false);
		}

		public static CustomHand active() {
			CustomHand m = Modules.get(CustomHand.class);
			return m != null && m.enabled() ? m : null;
		}
	}

	public static final class TimeWeather extends Module {
		public final BoolSetting changeTime = bool("Change time", GENERAL, true);
		public final NumberSetting time = number("Time of day", APPEARANCE, 6000, 0, 23999, 250, v -> {
			long t = ((long) v + 6000) % 24000;
			return String.format(java.util.Locale.ROOT, "%02d:%02d", t / 1000, (t % 1000) * 60 / 1000);
		});
		public final ChoiceSetting weather = choice("Weather", APPEARANCE, "Clear", "Server", "Clear", "Rain", "Thunder");

		public TimeWeather() {
			super("Time and Weather", "cloud-sun", Category.VISUAL, false);
		}

		public static long overrideTime(long total) {
			TimeWeather m = Modules.get(TimeWeather.class);
			if (m == null || !m.enabled() || !m.changeTime.on()) {
				return total;
			}
			return (total / 24000L) * 24000L + (long) m.time.v();
		}

		public static float rain(float vanilla) {
			TimeWeather m = Modules.get(TimeWeather.class);
			if (m == null || !m.enabled()) {
				return vanilla;
			}
			String w = m.weather.get();
			if ("Clear".equals(w)) {
				return 0f;
			}
			if ("Rain".equals(w) || "Thunder".equals(w)) {
				return 1f;
			}
			return vanilla;
		}

		public static float thunder(float vanilla) {
			TimeWeather m = Modules.get(TimeWeather.class);
			if (m == null || !m.enabled()) {
				return vanilla;
			}
			String w = m.weather.get();
			if ("Clear".equals(w) || "Rain".equals(w)) {
				return 0f;
			}
			if ("Thunder".equals(w)) {
				return 1f;
			}
			return vanilla;
		}
	}

	public static final class ClearFluids extends Module {
		public final BoolSetting water = bool("Clear water", GENERAL, true);
		public final BoolSetting lava = bool("Clear lava", GENERAL, true);
		public final NumberSetting distance = number("View distance", APPEARANCE, 96, 16, 256, 8, NumberSetting.integer(" blocks"));

		public ClearFluids() {
			super("Clear Water and Lava", "droplets", Category.VISUAL, false);
		}

		public static ClearFluids active() {
			ClearFluids m = Modules.get(ClearFluids.class);
			return m != null && m.enabled() ? m : null;
		}
	}

	public static final class ScreenOverlays extends Module {
		public final NumberSetting hurtCam = number("Hurt camera shake", APPEARANCE, 0, 0, 1, 0.05, NumberSetting.percent());
		public final NumberSetting fireHeight = number("Fire overlay lowered", APPEARANCE, 0.3, 0, 0.6, 0.02, NumberSetting.decimal(""));

		public ScreenOverlays() {
			super("Screen Overlays", "monitor", Category.VISUAL, false);
		}

		public static float hurtScale() {
			ScreenOverlays m = Modules.get(ScreenOverlays.class);
			return m != null && m.enabled() ? m.hurtCam.f() : 1f;
		}

		public static float fireOffset() {
			ScreenOverlays m = Modules.get(ScreenOverlays.class);
			return m != null && m.enabled() ? m.fireHeight.f() : 0f;
		}
	}
}
