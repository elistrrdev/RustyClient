package com.rustyclient.gui;

import com.rustyclient.core.Theme;
import com.rustyclient.core.setting.KeySetting;
import com.rustyclient.platform.Compat;
import com.rustyclient.render.Fonts;
import org.lwjgl.input.Keyboard;

import java.util.Locale;

public final class Widgets {
	private Widgets() {
	}

	public static String keyLabel(String name) {
		if (name == null || name.isEmpty() || KeySetting.NONE.equals(name)) {
			return "NONE";
		}
		if (name.startsWith("key.mouse.")) {
			String rest = name.substring("key.mouse.".length());
			if ("left".equals(rest)) {
				return "LMB";
			}
			if ("right".equals(rest)) {
				return "RMB";
			}
			if ("middle".equals(rest)) {
				return "MMB";
			}
			return "MOUSE" + rest.toUpperCase(Locale.ROOT);
		}
		String rest = name.startsWith("key.keyboard.") ? name.substring("key.keyboard.".length()) : name;
		rest = rest.replace("keypad.", "NUM");
		String side = "";
		if (rest.startsWith("left.")) {
			side = "L";
			rest = rest.substring(5);
		} else if (rest.startsWith("right.")) {
			side = "R";
			rest = rest.substring(6);
		}
		if ("control".equals(rest)) {
			rest = "CTRL";
		} else if ("win".equals(rest) || "super".equals(rest) || "gui".equals(rest)) {
			rest = "WIN";
		} else if ("bracket".equals(rest)) {
			rest = side.equals("L") ? "[" : "]";
		} else if ("page.up".equals(rest)) {
			rest = "PGUP";
		} else if ("page.down".equals(rest)) {
			rest = "PGDN";
		} else if ("caps.lock".equals(rest)) {
			rest = "CAPS";
		} else if ("grave.accent".equals(rest)) {
			rest = "`";
		} else if ("backspace".equals(rest)) {
			rest = "BKSP";
		} else if ("escape".equals(rest)) {
			rest = "ESC";
		} else if ("enter".equals(rest)) {
			rest = "ENTER";
		}
		if ("[".equals(rest) || "]".equals(rest)) {
			return rest;
		}
		String label = (side + rest).replace(".", "").toUpperCase(Locale.ROOT);
		if (label.length() > 9) {
			int code = Compat.keyCode(name);
			if (code > 0) {
				String lwjgl = Keyboard.getKeyName(code);
				if (lwjgl != null && !lwjgl.isEmpty()) {
					return lwjgl.toUpperCase(Locale.ROOT);
				}
			}
		}
		return label;
	}

	public static float keyChip(Ui ui, String label, float right, float cy, boolean listening) {
		float w = Math.max(44, ui.d.width(label, Fonts.Style.SEMIBOLD, 11) + 22);
		float h = 26;
		float x = right - w;
		int bg = listening ? Theme.accentSoft() : Theme.SURFACE_3;
		ui.d.round(x, cy - h / 2f, w, h, 6, bg);
		if (listening) {
			ui.d.ring(x, cy - h / 2f, w, h, 6, 1, Theme.accent());
		}
		ui.d.textCenter(label, x + w / 2f, cy, Fonts.Style.SEMIBOLD, 11, listening ? Theme.accentText() : Theme.TEXT_2);
		return w;
	}
}
