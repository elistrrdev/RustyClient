package com.rustyclient.gui;

public interface LegacyScreen {
	void init();

	void removed();

	void render(int mouseX, int mouseY, float partial);

	void mouseMoved(double x, double y);

	void mouseClicked(double x, double y, int button);

	void mouseReleased(double x, double y, int button);

	void mouseDragged(double x, double y, int button);

	void mouseScrolled(double x, double y, double delta);

	void keyPressed(char typedChar, int keyCode);

	void onClose();
}
