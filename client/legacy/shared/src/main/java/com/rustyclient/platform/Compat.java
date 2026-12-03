package com.rustyclient.platform;

import org.lwjgl.LWJGLException;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.DisplayMode;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class Compat {
	public static LegacyBridge bridge;
	public static LegacyGame game;

	private static final Map<String, Integer> NAME_TO_KEY = new HashMap<>();
	private static final Map<Integer, String> KEY_TO_NAME = new HashMap<>();

	static {
		bind(Keyboard.KEY_NONE, "key.keyboard.unknown");
		bind(Keyboard.KEY_ESCAPE, "key.keyboard.escape");
		bind(Keyboard.KEY_1, "key.keyboard.1");
		bind(Keyboard.KEY_2, "key.keyboard.2");
		bind(Keyboard.KEY_3, "key.keyboard.3");
		bind(Keyboard.KEY_4, "key.keyboard.4");
		bind(Keyboard.KEY_5, "key.keyboard.5");
		bind(Keyboard.KEY_6, "key.keyboard.6");
		bind(Keyboard.KEY_7, "key.keyboard.7");
		bind(Keyboard.KEY_8, "key.keyboard.8");
		bind(Keyboard.KEY_9, "key.keyboard.9");
		bind(Keyboard.KEY_0, "key.keyboard.0");
		bind(Keyboard.KEY_MINUS, "key.keyboard.minus");
		bind(Keyboard.KEY_EQUALS, "key.keyboard.equal");
		bind(Keyboard.KEY_BACK, "key.keyboard.backspace");
		bind(Keyboard.KEY_TAB, "key.keyboard.tab");
		bind(Keyboard.KEY_Q, "key.keyboard.q");
		bind(Keyboard.KEY_W, "key.keyboard.w");
		bind(Keyboard.KEY_E, "key.keyboard.e");
		bind(Keyboard.KEY_R, "key.keyboard.r");
		bind(Keyboard.KEY_T, "key.keyboard.t");
		bind(Keyboard.KEY_Y, "key.keyboard.y");
		bind(Keyboard.KEY_U, "key.keyboard.u");
		bind(Keyboard.KEY_I, "key.keyboard.i");
		bind(Keyboard.KEY_O, "key.keyboard.o");
		bind(Keyboard.KEY_P, "key.keyboard.p");
		bind(Keyboard.KEY_LBRACKET, "key.keyboard.left.bracket");
		bind(Keyboard.KEY_RBRACKET, "key.keyboard.right.bracket");
		bind(Keyboard.KEY_RETURN, "key.keyboard.enter");
		bind(Keyboard.KEY_LCONTROL, "key.keyboard.left.control");
		bind(Keyboard.KEY_A, "key.keyboard.a");
		bind(Keyboard.KEY_S, "key.keyboard.s");
		bind(Keyboard.KEY_D, "key.keyboard.d");
		bind(Keyboard.KEY_F, "key.keyboard.f");
		bind(Keyboard.KEY_G, "key.keyboard.g");
		bind(Keyboard.KEY_H, "key.keyboard.h");
		bind(Keyboard.KEY_J, "key.keyboard.j");
		bind(Keyboard.KEY_K, "key.keyboard.k");
		bind(Keyboard.KEY_L, "key.keyboard.l");
		bind(Keyboard.KEY_SEMICOLON, "key.keyboard.semicolon");
		bind(Keyboard.KEY_APOSTROPHE, "key.keyboard.apostrophe");
		bind(Keyboard.KEY_GRAVE, "key.keyboard.grave.accent");
		bind(Keyboard.KEY_LSHIFT, "key.keyboard.left.shift");
		bind(Keyboard.KEY_BACKSLASH, "key.keyboard.backslash");
		bind(Keyboard.KEY_Z, "key.keyboard.z");
		bind(Keyboard.KEY_X, "key.keyboard.x");
		bind(Keyboard.KEY_C, "key.keyboard.c");
		bind(Keyboard.KEY_V, "key.keyboard.v");
		bind(Keyboard.KEY_B, "key.keyboard.b");
		bind(Keyboard.KEY_N, "key.keyboard.n");
		bind(Keyboard.KEY_M, "key.keyboard.m");
		bind(Keyboard.KEY_COMMA, "key.keyboard.comma");
		bind(Keyboard.KEY_PERIOD, "key.keyboard.period");
		bind(Keyboard.KEY_SLASH, "key.keyboard.slash");
		bind(Keyboard.KEY_RSHIFT, "key.keyboard.right.shift");
		bind(Keyboard.KEY_MULTIPLY, "key.keyboard.keypad.multiply");
		bind(Keyboard.KEY_LMENU, "key.keyboard.left.alt");
		bind(Keyboard.KEY_SPACE, "key.keyboard.space");
		bind(Keyboard.KEY_CAPITAL, "key.keyboard.caps.lock");
		bind(Keyboard.KEY_F1, "key.keyboard.f1");
		bind(Keyboard.KEY_F2, "key.keyboard.f2");
		bind(Keyboard.KEY_F3, "key.keyboard.f3");
		bind(Keyboard.KEY_F4, "key.keyboard.f4");
		bind(Keyboard.KEY_F5, "key.keyboard.f5");
		bind(Keyboard.KEY_F6, "key.keyboard.f6");
		bind(Keyboard.KEY_F7, "key.keyboard.f7");
		bind(Keyboard.KEY_F8, "key.keyboard.f8");
		bind(Keyboard.KEY_F9, "key.keyboard.f9");
		bind(Keyboard.KEY_F10, "key.keyboard.f10");
		bind(Keyboard.KEY_NUMLOCK, "key.keyboard.num.lock");
		bind(Keyboard.KEY_SCROLL, "key.keyboard.scroll.lock");
		bind(Keyboard.KEY_NUMPAD7, "key.keyboard.keypad.7");
		bind(Keyboard.KEY_NUMPAD8, "key.keyboard.keypad.8");
		bind(Keyboard.KEY_NUMPAD9, "key.keyboard.keypad.9");
		bind(Keyboard.KEY_SUBTRACT, "key.keyboard.keypad.subtract");
		bind(Keyboard.KEY_NUMPAD4, "key.keyboard.keypad.4");
		bind(Keyboard.KEY_NUMPAD5, "key.keyboard.keypad.5");
		bind(Keyboard.KEY_NUMPAD6, "key.keyboard.keypad.6");
		bind(Keyboard.KEY_ADD, "key.keyboard.keypad.add");
		bind(Keyboard.KEY_NUMPAD1, "key.keyboard.keypad.1");
		bind(Keyboard.KEY_NUMPAD2, "key.keyboard.keypad.2");
		bind(Keyboard.KEY_NUMPAD3, "key.keyboard.keypad.3");
		bind(Keyboard.KEY_NUMPAD0, "key.keyboard.keypad.0");
		bind(Keyboard.KEY_DECIMAL, "key.keyboard.keypad.decimal");
		bind(Keyboard.KEY_F11, "key.keyboard.f11");
		bind(Keyboard.KEY_F12, "key.keyboard.f12");
		bind(Keyboard.KEY_NUMPADENTER, "key.keyboard.keypad.enter");
		bind(Keyboard.KEY_RCONTROL, "key.keyboard.right.control");
		bind(Keyboard.KEY_DIVIDE, "key.keyboard.keypad.divide");
		bind(Keyboard.KEY_SYSRQ, "key.keyboard.print.screen");
		bind(Keyboard.KEY_RMENU, "key.keyboard.right.alt");
		bind(Keyboard.KEY_PAUSE, "key.keyboard.pause");
		bind(Keyboard.KEY_HOME, "key.keyboard.home");
		bind(Keyboard.KEY_UP, "key.keyboard.up");
		bind(Keyboard.KEY_PRIOR, "key.keyboard.page.up");
		bind(Keyboard.KEY_LEFT, "key.keyboard.left");
		bind(Keyboard.KEY_RIGHT, "key.keyboard.right");
		bind(Keyboard.KEY_END, "key.keyboard.end");
		bind(Keyboard.KEY_DOWN, "key.keyboard.down");
		bind(Keyboard.KEY_NEXT, "key.keyboard.page.down");
		bind(Keyboard.KEY_INSERT, "key.keyboard.insert");
		bind(Keyboard.KEY_DELETE, "key.keyboard.delete");
		bind(Keyboard.KEY_LMETA, "key.keyboard.left.win");
		bind(Keyboard.KEY_RMETA, "key.keyboard.right.win");
	}

	private Compat() {
	}

	private static void bind(int code, String name) {
		NAME_TO_KEY.put(name, code);
		KEY_TO_NAME.put(code, name);
	}

	public static String gameVersion() {
		return bridge.gameVersion();
	}

	public static boolean is17() {
		return "1.7.10".equals(gameVersion());
	}

	public static boolean is18() {
		return "1.8.9".equals(gameVersion());
	}

	public static String keyName(int keyCode) {
		String name = KEY_TO_NAME.get(keyCode);
		if (name != null) {
			return name;
		}
		if (keyCode <= 0) {
			return "key.keyboard.unknown";
		}
		String raw = Keyboard.getKeyName(keyCode);
		return raw == null ? "key.keyboard.unknown" : "key.keyboard." + raw.toLowerCase(Locale.ROOT);
	}

	public static String mouseName(int button) {
		switch (button) {
			case 0:
				return "key.mouse.left";
			case 1:
				return "key.mouse.right";
			case 2:
				return "key.mouse.middle";
			default:
				return button >= 0 ? "key.mouse." + (button + 1) : "key.keyboard.unknown";
		}
	}

	public static int keyCode(String name) {
		if (name == null) {
			return Keyboard.KEY_NONE;
		}
		Integer code = NAME_TO_KEY.get(name);
		if (code != null) {
			return code;
		}
		if (name.startsWith("key.keyboard.")) {
			int idx = Keyboard.getKeyIndex(name.substring("key.keyboard.".length()).toUpperCase(Locale.ROOT));
			return Math.max(0, idx);
		}
		return Keyboard.KEY_NONE;
	}

	public static int mouseButton(String name) {
		if (name == null || !name.startsWith("key.mouse.")) {
			return -1;
		}
		String rest = name.substring("key.mouse.".length());
		switch (rest) {
			case "left":
				return 0;
			case "right":
				return 1;
			case "middle":
				return 2;
			default:
				try {
					return Integer.parseInt(rest) - 1;
				} catch (NumberFormatException e) {
					return -1;
				}
		}
	}

	public static boolean isKeyDown(String name) {
		if (name == null || "key.keyboard.unknown".equals(name)) {
			return false;
		}
		if (!bridge.windowActive()) {
			return false;
		}
		int mb = mouseButton(name);
		if (mb >= 0) {
			return mb < Mouse.getButtonCount() && Mouse.isButtonDown(mb);
		}
		int code = keyCode(name);
		return code > 0 && Keyboard.isKeyDown(code);
	}

	public static boolean isMcKeyDown(int mcKeyCode) {
		if (!bridge.windowActive() || mcKeyCode == 0) {
			return false;
		}
		if (mcKeyCode < 0) {
			int mb = mcKeyCode + 100;
			return mb >= 0 && mb < Mouse.getButtonCount() && Mouse.isButtonDown(mb);
		}
		return Keyboard.isKeyDown(mcKeyCode);
	}

	public static boolean hasControlDown() {
		return Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL);
	}

	public static boolean hasShiftDown() {
		return Keyboard.isKeyDown(Keyboard.KEY_LSHIFT) || Keyboard.isKeyDown(Keyboard.KEY_RSHIFT);
	}

	public static String optifineVersion() {
		try {
			Class<?> c = Class.forName("Config", false, Compat.class.getClassLoader());
			Object v = c.getMethod("getVersion").invoke(null);
			if (v instanceof String) {
				String s = (String) v;
				if (s.startsWith("OptiFine_")) {
					s = s.substring("OptiFine_".length());
				}
				int idx = s.indexOf('_');
				if (idx > 0 && idx + 1 < s.length() && s.substring(0, idx).startsWith("1.")) {
					s = s.substring(idx + 1);
				}
				return s.replace('_', ' ');
			}
		} catch (Throwable ignored) {
		}
		return null;
	}

	public static void prepareFullscreenToggle(boolean enteringFullscreen, boolean wantBorderless) {
		boolean borderless = enteringFullscreen && wantBorderless;
		System.setProperty("org.lwjgl.opengl.Window.undecorated", borderless ? "true" : "false");
		Display.setResizable(!enteringFullscreen);
		if (borderless) {
			Display.setLocation(0, 0);
		} else if (!enteringFullscreen) {
			Display.setLocation(-1, -1);
		}
	}

	public static void applyBorderlessFullscreen(boolean fullscreen, boolean wantBorderless) throws LWJGLException {
		if (fullscreen && wantBorderless) {
			DisplayMode dm = Display.getDesktopDisplayMode();
			System.setProperty("org.lwjgl.opengl.Window.undecorated", "true");
			Display.setFullscreen(false);
			Display.setResizable(false);
			Display.setLocation(0, 0);
			if (!dm.equals(Display.getDisplayMode()) || Display.isFullscreen()) {
				Display.setDisplayMode(dm);
			}
		} else {
			System.setProperty("org.lwjgl.opengl.Window.undecorated", "false");
			Display.setResizable(!fullscreen);
			if (!fullscreen) {
				Display.setLocation(-1, -1);
			}
			Display.setFullscreen(fullscreen);
		}
	}

	public static DisplayMode applyRefreshFullscreen(boolean fullScreen, boolean borderless, int width, int height) throws LWJGLException {
		if (!Display.isCreated()) {
			return null;
		}
		if (!fullScreen) {
			if ("true".equals(System.getProperty("org.lwjgl.opengl.Window.undecorated"))) {
				System.setProperty("org.lwjgl.opengl.Window.undecorated", "false");
				Display.setResizable(true);
				Display.setLocation(-1, -1);
				DisplayMode dm = new DisplayMode(Math.max(1, width), Math.max(1, height));
				Display.setDisplayMode(dm);
				return dm;
			}
			return null;
		}
		DisplayMode dm = Display.getDesktopDisplayMode();
		System.setProperty("org.lwjgl.opengl.Window.undecorated", borderless ? "true" : "false");
		Display.setFullscreen(false);
		Display.setLocation(borderless ? 0 : -1, borderless ? 0 : -1);
		Display.setResizable(!borderless);
		Display.setDisplayMode(dm);
		if (!borderless) {
			Display.setFullscreen(true);
		}
		return dm;
	}
}
