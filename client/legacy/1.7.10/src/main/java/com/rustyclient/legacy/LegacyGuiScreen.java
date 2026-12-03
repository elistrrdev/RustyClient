package com.rustyclient.legacy;

import com.rustyclient.gui.LegacyScreen;
import com.rustyclient.gui.RustyScreen;
import com.rustyclient.platform.Compat;
import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

public final class LegacyGuiScreen extends GuiScreen {
	public final LegacyScreen controller;

	public LegacyGuiScreen(LegacyScreen controller) {
		this.controller = controller;
	}

	private double gx(int x) {
		return Mouse.isCreated() ? Mouse.getX() / (double) Compat.bridge.guiScale() : x;
	}

	private double gy(int y) {
		return Mouse.isCreated() ? (this.mc.displayHeight - Mouse.getY()) / (double) Compat.bridge.guiScale() : y;
	}

	private double eventGx() {
		return Mouse.getEventX() / (double) Compat.bridge.guiScale();
	}

	private double eventGy() {
		return (this.mc.displayHeight - Mouse.getEventY()) / (double) Compat.bridge.guiScale();
	}

	@Override
	public void initGui() {
		controller.init();
	}

	@Override
	public void onGuiClosed() {
		controller.removed();
	}

	@Override
	public boolean doesGuiPauseGame() {
		return false;
	}

	@Override
	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		controller.mouseMoved(gx(mouseX), gy(mouseY));
		controller.render(mouseX, mouseY, partialTicks);
	}

	@Override
	protected void mouseClicked(int mouseX, int mouseY, int button) {
		controller.mouseClicked(Mouse.isCreated() ? eventGx() : mouseX, Mouse.isCreated() ? eventGy() : mouseY, button);
	}

	@Override
	protected void mouseMovedOrUp(int mouseX, int mouseY, int state) {
		double x = Mouse.isCreated() ? eventGx() : mouseX;
		double y = Mouse.isCreated() ? eventGy() : mouseY;
		if (state >= 0) {
			controller.mouseReleased(x, y, state);
		} else {
			controller.mouseMoved(x, y);
		}
	}

	@Override
	protected void mouseClickMove(int mouseX, int mouseY, int button, long timeSinceLastClick) {
		controller.mouseDragged(Mouse.isCreated() ? eventGx() : mouseX, Mouse.isCreated() ? eventGy() : mouseY, button);
	}

	@Override
	public void handleMouseInput() {
		super.handleMouseInput();
		int d = Mouse.getEventDWheel();
		if (d != 0) {
			controller.mouseScrolled(eventGx(), eventGy(), d > 0 ? 1.0 : -1.0);
		}
	}

	@Override
	public void handleKeyboardInput() {
		if (!Keyboard.getEventKeyState() && controller instanceof RustyScreen) {
			((RustyScreen) controller).releaseKey(Keyboard.getEventKey());
		}
		super.handleKeyboardInput();
	}

	@Override
	protected void keyTyped(char typedChar, int keyCode) {
		controller.keyPressed(typedChar, keyCode);
	}
}
