package com.rustyclient.module.utility;

import com.rustyclient.RustyClient;
import com.rustyclient.core.Category;
import com.rustyclient.core.Module;
import com.rustyclient.core.Modules;
import com.rustyclient.core.TextHud;
import com.rustyclient.core.setting.BoolSetting;
import com.rustyclient.core.setting.ChoiceSetting;
import com.rustyclient.core.setting.KeySetting;
import com.rustyclient.core.setting.NumberSetting;
import com.rustyclient.core.setting.SlotsSetting;
import com.rustyclient.core.setting.TextSetting;
import com.rustyclient.module.ClientSettings;
import com.rustyclient.platform.Compat;
import com.rustyclient.render.Draw;
import com.rustyclient.render.Fonts;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.stream.Stream;

public final class Utilities {
	private Utilities() {
	}

	public static final class ToggleSprint extends TextHud {
		private final ChoiceSetting mode = choice("Sprint mode", GENERAL, "Toggle", "Toggle", "Hold");
		private final BoolSetting toggled = bool("Sprint toggled", GENERAL, true);
		private final BoolSetting sneak = bool("Toggle sneak", GENERAL, false);
		private final BoolSetting actionBar = bool("Action bar message", GENERAL, true);
		private final BoolSetting showHud = bool("Show status on HUD", GENERAL, true);
		private final BoolSetting keepVanilla = bool("Allow vanilla sprinting", GENERAL, true);
		private final BoolSetting brackets = bool("Brackets around status", APPEARANCE, false);
		private boolean sneaking;

		public ToggleSprint() {
			super("Toggle Sprint", "footprints", Category.UTILITY, false, 0.01, 0.97);
			background.set(false);
			showLabel.set(false);
			toggled.visibleWhen(() -> mode.is("Toggle"));
		}

		public static ToggleSprint active() {
			ToggleSprint t = Modules.get(ToggleSprint.class);
			return t != null && t.enabled() ? t : null;
		}

		@Override
		public boolean visibleNow() {
			return showHud.on() && status() != null;
		}

		private String status() {
			if (!Compat.bridge.inWorld()) {
				return null;
			}
			if (sneaking) {
				return "Sneaking (Toggled)";
			}
			if (Compat.game.keyBindingDown("sneak") && Compat.game.isPlayerSneaking()) {
				return "Sneaking (Key Held)";
			}
			if (mode.is("Toggle") && toggled.on()) {
				return "Sprinting (Toggled)";
			}
			if (Compat.game.keyBindingDown("sprint")) {
				return "Sprinting (Key Held)";
			}
			if (Compat.game.isPlayerSprinting()) {
				return "Sprinting (Vanilla)";
			}
			return null;
		}

		public boolean shouldSprint() {
			return mode.is("Toggle") ? toggled.on() : Compat.game.keyBindingDown("sprint");
		}

		public boolean sneaking() {
			return sneaking;
		}

		public boolean allowsVanilla() {
			return keepVanilla.on();
		}

		@Override
		public void tick() {
			if (Compat.bridge.isScreenOpen() || !Compat.bridge.inWorld() || Compat.bridge.playerDead()) {
				return;
			}
			if (mode.is("Toggle")) {
				while (Compat.game.consumeSprintClick()) {
					toggled.toggle();
					if (!toggled.on()) {
						Compat.game.setKeyDown("sprint", false);
						if (!Compat.game.isUnderWater()) {
							Compat.game.setSprinting(false);
						}
					}
					notify("Toggle Sprint", toggled.on());
				}
			}
			if (sneak.on()) {
				while (Compat.game.consumeSneakClick()) {
					sneaking = !sneaking;
					notify("Toggle Sneak", sneaking);
				}
			} else {
				sneaking = false;
			}
		}

		private void notify(String what, boolean on) {
			if (actionBar.on()) {
				Compat.bridge.overlayMessage(what + ": " + (on ? "ON" : "OFF"));
			}
		}

		@Override
		protected void onEnable() {
			Compat.game.clearSprintSneakClicks();
		}

		@Override
		protected void onDisable() {
			sneaking = false;
		}

		@Override
		protected String label() {
			return "";
		}

		@Override
		protected String value() {
			String status = status();
			if (status == null) {
				status = "Sprinting (Toggled)";
			}
			return brackets.on() ? "[" + status + "]" : status;
		}
	}

	public static final class AutoGG extends Module {
		private final TextSetting message = text("Message", GENERAL, "gg", 64);
		private final TextSetting triggers = text("Trigger words", GENERAL, "you won,winner:,victory!,1st killer,game over,you died! want to play again", 256);
		private final NumberSetting delay = number("Delay", APPEARANCE, 1, 0, 5, 0.25, NumberSetting.decimal("s"));
		private long sendAt = -1;
		private long lastSent;

		public AutoGG() {
			super("Auto GG", "party-popper", Category.UTILITY, false);
		}

		public void onMessage(String rawText) {
			String ip = Compat.bridge.serverIp();
			if (!enabled() || ip == null || ip.isEmpty() || rawText == null) {
				return;
			}
			String s = rawText.replaceAll("\u00a7.", "").toLowerCase(Locale.ROOT);
			for (String trigger : triggers.get().toLowerCase(Locale.ROOT).split(",")) {
				String t = trigger.trim();
				if (!t.isEmpty() && s.contains(t)) {
					if (System.currentTimeMillis() - lastSent > 10000 && sendAt < 0) {
						sendAt = System.currentTimeMillis() + Math.round(delay.v() * 1000);
					}
					return;
				}
			}
		}

		@Override
		public void tick() {
			if (sendAt > 0 && System.currentTimeMillis() >= sendAt) {
				sendAt = -1;
				lastSent = System.currentTimeMillis();
				if (Compat.bridge.inWorld() && !message.get().trim().isEmpty()) {
					Compat.game.sendChatMessage(message.get().trim());
				}
			}
		}
	}

	public static final class ScreenshotHelper extends Module {
		private final BoolSetting copy = bool("Copy to clipboard", GENERAL, true);
		private final BoolSetting announce = bool("Chat message with actions", GENERAL, true);
		private final KeySetting folderKey = key("Open folder key", KEYBIND, KeySetting.NONE);
		private boolean screenshotWas;
		private boolean folderWas;
		private long lookAfter = -1;
		private long since;

		public ScreenshotHelper() {
			super("Screenshot Helper", "camera", Category.UTILITY, false);
		}

		private Path dir() {
			return Compat.bridge.gameDir().resolve("screenshots");
		}

		@Override
		public void alwaysTick() {
			if (!enabled()) {
				return;
			}
			boolean down = Compat.isKeyDown(Compat.game.screenshotKeyName());
			if (down && !screenshotWas) {
				since = System.currentTimeMillis() - 1000;
				lookAfter = System.currentTimeMillis() + 400;
			}
			screenshotWas = down;
			boolean folder = folderKey.bound() && !Compat.bridge.isScreenOpen() && Compat.isKeyDown(folderKey.get());
			if (folder && !folderWas) {
				RustyClient.openFolder(dir());
			}
			folderWas = folder;
			if (lookAfter > 0 && System.currentTimeMillis() > lookAfter) {
				Path latest = latest();
				if (latest != null) {
					lookAfter = -1;
					handle(latest);
				} else if (System.currentTimeMillis() - lookAfter > 4000) {
					lookAfter = -1;
				}
			}
		}

		private Path latest() {
			Path folder = dir();
			if (!Files.isDirectory(folder)) {
				return null;
			}
			try (Stream<Path> files = Files.list(folder)) {
				Path best = null;
				FileTime bestTime = null;
				for (Path p : (Iterable<Path>) files::iterator) {
					if (!p.toString().endsWith(".png")) {
						continue;
					}
					FileTime t = Files.getLastModifiedTime(p);
					if (t.toMillis() < since) {
						continue;
					}
					if (best == null || t.compareTo(bestTime) > 0) {
						best = p;
						bestTime = t;
					}
				}
				return best;
			} catch (Exception e) {
				return null;
			}
		}

		private void handle(Path file) {
			if (copy.on()) {
				copyImage(file);
			}
			if (announce.on() && Compat.bridge.inWorld()) {
				Compat.game.notifyScreenshot(file, dir(), copy.on());
			}
		}

		private static void copyImage(Path file) {
			final String path = file.toAbsolutePath().toString().replace("'", "''");
			final String script = "Add-Type -AssemblyName System.Windows.Forms; Add-Type -AssemblyName System.Drawing; $img = [System.Drawing.Image]::FromFile('" + path + "'); [System.Windows.Forms.Clipboard]::SetImage($img); $img.Dispose()";
			Thread thread = new Thread(() -> {
				try {
					new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-STA", "-WindowStyle", "Hidden", "-Command", script).redirectErrorStream(true).start().waitFor();
				} catch (Exception e) {
					RustyClient.warn("could not copy screenshot", e);
				}
			}, "rustyclient-clipboard");
			thread.setDaemon(true);
			thread.start();
		}
	}

	public static final class Chat extends Module {
		public final BoolSetting timestamps = bool("Timestamps", GENERAL, true);
		public final BoolSetting stack = bool("Stack repeated messages", GENERAL, true);
		public final BoolSetting longer = bool("Longer chat history", GENERAL, true);
		public final BoolSetting copy = bool("Right click to copy", GENERAL, true);
		public final ChoiceSetting format = choice("Timestamp format", APPEARANCE, "24 hour", "24 hour", "12 hour", "With seconds");
		public final ChoiceSetting font = choice("Font", "Text", "Global", "Global", "Vanilla", "Rusty Client");
		public final ChoiceSetting weight = choice("Font weight", "Text", "Medium", "Medium", "SemiBold", "Bold");
		public final BoolSetting shadow = bool("Text shadow", "Text", true);

		public Chat() {
			super("Chat", "message-square", Category.UTILITY, false);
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

		public Fonts.Style style() {
			if (weight.is("SemiBold")) {
				return Fonts.Style.SEMIBOLD;
			}
			return weight.is("Bold") ? Fonts.Style.BOLD : Fonts.Style.MEDIUM;
		}

		public static void drawCustomLine(String text, float x, float y, float gs, int alphaByte) {
			Chat chat = active();
			if (chat == null || chat.vanillaFont() || alphaByte <= 0 || text == null) {
				return;
			}
			Draw d = new Draw(gs);
			try {
				int color = (alphaByte << 24) | 0xFFFFFF;
				d.styledText(text, x, y + 4f, chat.style(), 9f, color, chat.shadow.on());
			} finally {
				d.end();
			}
		}

		public static Chat active() {
			Chat c = Modules.get(Chat.class);
			return c != null && c.enabled() ? c : null;
		}

		public String stampPrefix() {
			if (!timestamps.on()) {
				return null;
			}
			String pattern;
			if (format.is("12 hour")) {
				pattern = "h:mm";
			} else if (format.is("With seconds")) {
				pattern = "HH:mm:ss";
			} else {
				pattern = "HH:mm";
			}
			return "[" + LocalTime.now().format(DateTimeFormatter.ofPattern(pattern, Locale.ROOT)) + "] ";
		}

		public int historyLimit(int vanilla) {
			return longer.on() ? Math.max(vanilla, 1000) : vanilla;
		}
	}

	public static final class HotbarLock extends Module {
		public final BoolSetting drop = bool("Block dropping items", GENERAL, true);
		public final BoolSetting allowSneak = bool("Allow drop while sneaking", GENERAL, true);
		public final BoolSetting scroll = bool("Lock scroll wheel", GENERAL, false);
		public final SlotsSetting slots = add(new SlotsSetting("protected_slots", "Protected slots", "Slots"));

		public HotbarLock() {
			super("Hotbar Lock", "lock", Category.UTILITY, false);
		}

		@Override
		protected boolean hasToggleKey() {
			return true;
		}

		public void beforeInput() {
			if (!enabled() || !Compat.bridge.inWorld() || Compat.bridge.isScreenOpen()) {
				return;
			}
			boolean sneakOk = allowSneak.on() && Compat.game.isPlayerSneaking();
			if (!slots.protects(Compat.game.selectedHotbarSlot())) {
				return;
			}
			if (drop.on() && !sneakOk) {
				Compat.game.consumeDropClicks();
			}
		}

		public boolean blocksScroll() {
			return enabled() && scroll.on() && slots.protects(Compat.game.selectedHotbarSlot());
		}
	}

	public static final class MenuBlur extends Module {
		public final BoolSetting containers = bool("Blur inventories", GENERAL, true);
		public final BoolSetting chat = bool("Blur chat screen", GENERAL, false);
		public final NumberSetting dim = number("Dim background", APPEARANCE, 0.25, 0, 0.8, 0.05, NumberSetting.percent());
		public final NumberSetting strength = number("Blur strength", APPEARANCE, 5, 1, 10, 1, NumberSetting.integer(""));

		public MenuBlur() {
			super("Menu Blur", "aperture", Category.UTILITY, false);
		}

		public boolean blurs(Object screen) {
			if (!enabled() || screen == null) {
				return false;
			}
			boolean container = Compat.game.isContainerScreen(screen) && containers.on();
			boolean chatScreen = Compat.bridge.isChatScreenOpen() && chat.on();
			return container || chatScreen;
		}

		public static int blurriness() {
			Object screen = Compat.game.currentScreen();
			if (screen == null) {
				return 0;
			}
			if (Compat.bridge.isMenuScreen(screen)) {
				ClientSettings settings = ClientSettings.get();
				return settings == null || settings.blurBehind.on() ? 5 : 0;
			}
			MenuBlur blur = Modules.get(MenuBlur.class);
			return blur != null && blur.blurs(screen) ? blur.strength.i() : 0;
		}
	}
}
