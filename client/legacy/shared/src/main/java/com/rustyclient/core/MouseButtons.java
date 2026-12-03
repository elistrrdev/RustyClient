package com.rustyclient.core;

import com.rustyclient.platform.Compat;
import org.lwjgl.input.Mouse;

import java.util.HashSet;
import java.util.Set;

public final class MouseButtons {
	private static final Set<Integer> DOWN = new HashSet<>();

	private MouseButtons() {
	}

	public static void update(int button, boolean pressed) {
		if (pressed) {
			DOWN.add(button);
		} else {
			DOWN.remove(button);
		}
	}

	public static boolean down(int button) {
		if (!Compat.bridge.windowActive()) {
			DOWN.clear();
			return false;
		}
		if (button >= 0 && button < Mouse.getButtonCount()) {
			return Mouse.isButtonDown(button);
		}
		return DOWN.contains(button);
	}
}
