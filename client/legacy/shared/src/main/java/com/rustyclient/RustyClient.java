package com.rustyclient;

import com.rustyclient.core.Clicks;
import com.rustyclient.core.Combat;
import com.rustyclient.core.Config;
import com.rustyclient.core.HudModule;
import com.rustyclient.core.Module;
import com.rustyclient.core.Modules;
import com.rustyclient.core.Profiles;
import com.rustyclient.core.Theme;
import com.rustyclient.gui.HudEditorScreen;
import com.rustyclient.gui.RustyScreen;
import com.rustyclient.module.ClientSettings;
import com.rustyclient.module.ModuleList;
import com.rustyclient.module.hud.InfoHuds;
import com.rustyclient.module.visual.Visuals;
import com.rustyclient.platform.Compat;
import com.rustyclient.platform.LegacyBridge;
import com.rustyclient.platform.LegacyGame;
import com.rustyclient.render.Draw;

import java.nio.file.Path;

public final class RustyClient {
	public static final long START = System.currentTimeMillis();
	private static final Combat.EntityProbe PROBE = new Combat.EntityProbe() {
		@Override
		public int hurtTime(Object entity) {
			return Compat.game.entityHurtTime(entity);
		}

		@Override
		public boolean alive(Object entity) {
			return Compat.game.entityAlive(entity);
		}
	};
	private static boolean menuKeyDown;
	private static boolean pollingFrame;
	private static boolean menuOpenedInFrame;

	private RustyClient() {
	}

	public static void init(LegacyBridge bridge, LegacyGame game) {
		Compat.bridge = bridge;
		Compat.game = game;
		ModuleList.registerAll();
		Config.load();
		Profiles.init();
		Theme.refresh(true);
		bridge.refreshFullscreen();
		bridge.infoLog("rusty client " + version() + " ready with " + Modules.all().size() + " modules");
	}

	public static void shutdown() {
		Config.save();
	}

	public static String version() {
		return Compat.bridge.clientVersion();
	}

	public static void info(String msg) {
		Compat.bridge.infoLog(msg);
	}

	public static void warn(String msg, Throwable err) {
		Compat.bridge.warnLog(msg, err);
	}

	public static void openFolder(Path path) {
		Compat.bridge.openFolder(path);
	}

	public static void tick() {
		pollKeys();
		boolean inWorld = Compat.bridge.inWorld();
		for (Module module : Modules.all()) {
			try {
				module.alwaysTick();
				if (module.enabled() && inWorld) {
					module.tick();
				}
			} catch (Throwable t) {
				Compat.bridge.warnLog("module " + module.id + " failed to tick", t);
			}
		}
		Combat.tick(inWorld, inWorld ? Compat.game.playerHurtTime() : 0, PROBE);
		Profiles.tick();
		Config.tick();
	}

	public static boolean consumeMenuOpenedInFrame() {
		boolean value = menuOpenedInFrame;
		menuOpenedInFrame = false;
		return value;
	}

	public static void pollKeys() {
		Clicks.poll();
		if (Compat.bridge.isScreenOpen()) {
			menuKeyDown = true;
			menuOpenedInFrame = false;
			for (Module module : Modules.all()) {
				module.holdKey();
			}
			return;
		}
		ClientSettings settings = ClientSettings.get();
		boolean down = settings != null && Compat.isKeyDown(settings.menuKey.get());
		if (down && !menuKeyDown && Compat.bridge.inWorld()) {
			menuOpenedInFrame = pollingFrame;
			RustyScreen.open();
		}
		menuKeyDown = down;
		for (Module module : Modules.all()) {
			if (module.toggleKey.bound()) {
				module.pollKey(Compat.isKeyDown(module.toggleKey.get()));
			}
		}
	}

	public static void drawHudModules(boolean editing) {
		drawHudModules(editing, false);
	}

	public static void drawHudModules(boolean editing, boolean menu) {
		for (HudModule hud : Modules.hud()) {
			if (!hud.enabled() || (!editing && !hud.visibleNow())) {
				continue;
			}
			if (menu && hud.dimsWithMenu()) {
				continue;
			}
			Draw d = new Draw(hud.unitPx());
			try {
				d.hudText(hud.vanillaFont());
				d.origin(Math.round(hud.pixelX()), Math.round(hud.pixelY()));
				hud.render(d, editing);
			} catch (Throwable t) {
				Compat.bridge.warnLog("hud module " + hud.id + " failed to render", t);
			} finally {
				d.end();
			}
		}
	}

	public static HudModule hudAt(float pixelX, float pixelY) {
		for (int i = Modules.hud().size() - 1; i >= 0; i--) {
			HudModule hud = Modules.hud().get(i);
			if (!hud.enabled()) {
				continue;
			}
			float x = hud.pixelX(), y = hud.pixelY();
			if (pixelX >= x && pixelY >= y && pixelX < x + hud.pixelWidth() && pixelY < y + hud.pixelHeight()) {
				return hud;
			}
		}
		return null;
	}

	private static void drawMenuDimmed() {
		for (HudModule hud : Modules.hud()) {
			if (!hud.enabled() || !hud.dimsWithMenu()) {
				continue;
			}
			Draw d = new Draw(hud.unitPx());
			try {
				d.hudText(hud.vanillaFont());
				d.origin(Math.round(hud.pixelX()), Math.round(hud.pixelY()));
				hud.render(d, true);
			} catch (Throwable t) {
				Compat.bridge.warnLog("hud module " + hud.id + " failed to render", t);
			} finally {
				d.end();
			}
		}
	}

	public static void renderHud(boolean menuScreenOpen) {
		pollingFrame = true;
		try {
			pollKeys();
		} finally {
			pollingFrame = false;
		}
		if (Compat.bridge.inWorld() && !menuScreenOpen) {
			Visuals.DamageTint tint = Modules.get(Visuals.DamageTint.class);
			if (tint != null && tint.enabled()) {
				Draw d = new Draw(1f);
				try {
					tint.draw(d, Draw.windowWidth(), Draw.windowHeight());
				} finally {
					d.end();
				}
			}
			InfoHuds.ArmorStatus armor = Modules.get(InfoHuds.ArmorStatus.class);
			if (armor != null) {
				armor.drawHands();
			}
		}
		ClientSettings settings = ClientSettings.get();
		if (settings != null && settings.hideInF3.on() && Compat.bridge.debugOpen()) {
			return;
		}
		if (menuScreenOpen) {
			drawMenuDimmed();
		} else {
			drawHudModules(HudEditorScreen.editing());
		}
	}
}
