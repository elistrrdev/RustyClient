package com.rustyclient.module;

import com.rustyclient.core.Category;
import com.rustyclient.core.Module;
import com.rustyclient.core.Modules;
import com.rustyclient.core.setting.BoolSetting;
import com.rustyclient.core.setting.NumberSetting;
import com.rustyclient.platform.Compat;

import java.util.function.DoubleFunction;

public final class Performance extends Module {
	public static final String FRAME_RATE = "Frame rate";
	public static final String WINDOW = "Window";
	public static final String ENTITIES = "Entity distance";
	public static final String PARTICLES = "Particles";
	public static final String MODS = "Optimization mods";
	public static final int UNLIMITED = 260;
	public static final int FAR = 129;

	public final BoolSetting limitUnfocused = bool("Limit FPS when unfocused", FRAME_RATE, false);
	public final NumberSetting unfocusedFps = number("Unfocused FPS", FRAME_RATE, 30, 5, 120, 5, NumberSetting.integer(" FPS"));
	public final BoolSetting limitMenus = bool("Limit FPS in menus", FRAME_RATE, false);
	public final NumberSetting menuFps = number("Menu FPS", FRAME_RATE, 60, 10, 240, 5, NumberSetting.integer(" FPS"));
	public final BoolSetting borderless = bool("Borderless fullscreen", WINDOW, false);
	public final NumberSetting players = number("Players", ENTITIES, FAR, 8, FAR, 1, blocks());
	public final NumberSetting mobs = number("Mobs", ENTITIES, FAR, 8, FAR, 1, blocks());
	public final NumberSetting items = number("Dropped items", ENTITIES, FAR, 8, FAR, 1, blocks());
	public final NumberSetting armorStands = number("Armor stands", ENTITIES, FAR, 8, FAR, 1, blocks());
	public final NumberSetting frames = number("Item frames and paintings", ENTITIES, FAR, 8, FAR, 1, blocks());
	public final NumberSetting others = number("Other entities", ENTITIES, FAR, 8, FAR, 1, blocks());
	public final NumberSetting blockEntities = number("Chests, signs and other block entities", ENTITIES, FAR, 8, FAR, 1, blocks());
	public final BoolSetting explosions = bool("Show explosions", PARTICLES, true);
	public final BoolSetting blockParticles = bool("Show block breaking and running particles", PARTICLES, true);
	public final BoolSetting potions = bool("Show potion effect swirls", PARTICLES, true);
	public final BoolSetting rain = bool("Show rain splashes", PARTICLES, true);
	public final BoolSetting drips = bool("Show dripping liquids", PARTICLES, true);
	public final BoolSetting fireworks = bool("Show firework sparks", PARTICLES, true);

	public Performance() {
		super("Performance", "gauge", Category.UTILITY, true);
		unfocusedFps.visibleWhen(limitUnfocused::on);
		menuFps.visibleWhen(limitMenus::on);
		armorStands.visibleWhen(Compat::is18);
		borderless.onChange(() -> Compat.bridge.refreshFullscreen());
	}

	private static DoubleFunction<String> blocks() {
		return v -> v >= FAR ? "Unlimited" : Math.round(v) + " blocks";
	}

	public static Performance get() {
		return Modules.get(Performance.class);
	}

	@Override
	public boolean hidden() {
		return true;
	}

	@Override
	protected boolean hasToggleKey() {
		return false;
	}

	@Override
	public boolean enabled() {
		return true;
	}

	public static int framerate(int vanilla) {
		Performance p = get();
		if (p == null) {
			return vanilla;
		}
		int limit = vanilla;
		if (p.limitUnfocused.on() && !Compat.bridge.windowActive()) {
			limit = Math.min(limit, p.unfocusedFps.i());
		}
		if (p.limitMenus.on() && Compat.bridge.inWorld() && Compat.bridge.isScreenOpen()) {
			limit = Math.min(limit, p.menuFps.i());
		}
		return limit >= UNLIMITED ? vanilla : limit;
	}

	public static boolean borderlessFullscreen() {
		Performance p = get();
		return p != null && p.borderless.on();
	}

	public static boolean hideBlockParticles() {
		Performance p = get();
		return p != null && !p.blockParticles.on();
	}
}
