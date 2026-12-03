package com.rustyclient.platform;

import com.rustyclient.core.HudModule;

import java.nio.file.Path;
import java.util.List;

public interface LegacyBridge {
	final class ModStatus {
		public final String name;
		public final String description;
		public final String version;

		public ModStatus(String name, String description, String version) {
			this.name = name;
			this.description = description;
			this.version = version;
		}
	}

	String gameVersion();

	String clientVersion();

	Path gameDir();

	Path configDir();

	void openFolder(Path dir);

	void infoLog(String msg);

	void warnLog(String msg, Throwable err);

	float guiScale();

	int windowWidth();

	int windowHeight();

	boolean windowActive();

	boolean inGameFocus();

	boolean debugOpen();

	void refreshFullscreen();

	void setTextInput(boolean enabled);

	void syncUserFlag();

	void openMenu(Object screen);

	void closeScreen();

	boolean isScreenOpen();

	boolean isMenuScreen(Object screen);

	boolean isChatScreenOpen();

	String clipboard();

	void setClipboard(String text);

	boolean keyAttackDown();

	boolean keyUseDown();

	String username();

	String uuid();

	boolean inWorld();

	boolean singleplayer();

	String serverIp();

	String dimensionId();

	double[] playerPos();

	boolean playerDead();

	int fps();

	void overlayMessage(String text);

	void addChatMessage(String text);

	List<ModStatus> optimizationMods();

	void drawBlurBehind();

	void drawHudModulesInMenu();

	HudModule hudAt(float pixelX, float pixelY);

	void beginDraw();

	void endDraw();

	void bindTexture(int glId);

	void unbindTexture();

	void disableTexture2D();

	void enableTexture2D();

	void scissor(int x, int y, int w, int h);

	void endScissor();

	int vanillaWidth(String text, boolean bold);

	void drawVanillaString(String text, float pixelX, float pixelY, float scale, int argb, boolean bold, boolean shadow);

	void drawPlayerHead(float pixelX, float pixelY, float pixelSize);

	void drawItem(Object stack, float pixelX, float pixelY, float pixelSize, boolean decorations);

	void drawResourceTexture(String texture, int texW, int texH, float u, float v, int uw, int vh, float pixelX, float pixelY, float scale, int argb);

	void drawResourceRegion(String texture, int texW, int texH, float u, float v, float uw, float vh, float pixelX, float pixelY, float pixelW, float pixelH, int argb, boolean rotate90);

	void drawTabPlayerHead(Object entry, float pixelX, float pixelY, float pixelSize);

	void drawParticlesOverlay();
}
