package com.rustyclient.legacy;

import com.mojang.authlib.GameProfile;
import com.rustyclient.RustyClient;
import com.rustyclient.core.HudModule;
import com.rustyclient.gui.LegacyScreen;
import com.rustyclient.gui.RustyScreen;
import com.rustyclient.platform.Compat;
import com.rustyclient.platform.LegacyBridge;
import com.rustyclient.module.Performance;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.ModContainer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ResourceLocation;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.DisplayMode;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public final class LegacyBridgeImpl implements LegacyBridge {
	private static final Logger LOG = LogManager.getLogger("rustyclient");
	private static final RenderItem ITEM_RENDERER = new RenderItem();
	private boolean drawing;

	@Override
	public String gameVersion() {
		return "1.7.10";
	}

	@Override
	public String clientVersion() {
		ModContainer mod = Loader.instance().getIndexedModList().get("rustyclient");
		return mod != null ? mod.getDisplayVersion() : "1.0.6";
	}

	@Override
	public Path gameDir() {
		return Minecraft.getMinecraft().mcDataDir.toPath();
	}

	@Override
	public Path configDir() {
		return Loader.instance().getConfigDir().toPath();
	}

	@Override
	public void openFolder(Path dir) {
		try {
			Files.createDirectories(dir);
			new ProcessBuilder("explorer.exe", dir.toAbsolutePath().toString()).start();
		} catch (Exception e) {
			LOG.warn("could not open {}", dir, e);
		}
	}

	@Override
	public void infoLog(String msg) {
		LOG.info(msg);
	}

	@Override
	public void warnLog(String msg, Throwable err) {
		LOG.warn(msg, err);
	}

	@Override
	public float guiScale() {
		Minecraft mc = Minecraft.getMinecraft();
		int s = new ScaledResolution(mc, mc.displayWidth, mc.displayHeight).getScaleFactor();
		return Math.max(1, s);
	}

	@Override
	public int windowWidth() {
		return Math.max(1, Minecraft.getMinecraft().displayWidth);
	}

	@Override
	public int windowHeight() {
		return Math.max(1, Minecraft.getMinecraft().displayHeight);
	}

	@Override
	public boolean windowActive() {
		return Display.isCreated() && Display.isActive();
	}

	@Override
	public boolean inGameFocus() {
		Minecraft mc = Minecraft.getMinecraft();
		return mc.thePlayer != null && mc.theWorld != null && mc.currentScreen == null && mc.inGameHasFocus && Display.isCreated() && Display.isActive();
	}

	@Override
	public boolean debugOpen() {
		return Minecraft.getMinecraft().gameSettings.showDebugInfo;
	}

	@Override
	public void refreshFullscreen() {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc == null || !Display.isCreated()) {
			return;
		}
		try {
			DisplayMode dm = Compat.applyRefreshFullscreen(mc.isFullScreen(), Performance.borderlessFullscreen(), mc.displayWidth, mc.displayHeight);
			if (dm != null) {
				mc.resize(Math.max(1, dm.getWidth()), Math.max(1, dm.getHeight()));
			}
		} catch (Throwable t) {
			LOG.warn("failed refreshing fullscreen mode", t);
		}
	}

	@Override
	public void setTextInput(boolean enabled) {
		Keyboard.enableRepeatEvents(enabled);
	}

	@Override
	public void syncUserFlag() {
	}

	@Override
	public void openMenu(Object screen) {
		if (screen instanceof LegacyScreen) {
			Minecraft.getMinecraft().displayGuiScreen(new LegacyGuiScreen((LegacyScreen) screen));
		} else if (screen instanceof GuiScreen) {
			Minecraft.getMinecraft().displayGuiScreen((GuiScreen) screen);
		} else if (screen == null) {
			Minecraft.getMinecraft().displayGuiScreen(null);
		}
	}

	@Override
	public void closeScreen() {
		Minecraft.getMinecraft().displayGuiScreen(null);
	}

	@Override
	public boolean isScreenOpen() {
		return Minecraft.getMinecraft().currentScreen != null;
	}

	@Override
	public boolean isMenuScreen(Object screen) {
		return screen instanceof LegacyGuiScreen && ((LegacyGuiScreen) screen).controller instanceof RustyScreen;
	}

	@Override
	public boolean isChatScreenOpen() {
		return Minecraft.getMinecraft().ingameGUI != null && Minecraft.getMinecraft().ingameGUI.getChatGUI().getChatOpen();
	}

	@Override
	public String clipboard() {
		return GuiScreen.getClipboardString();
	}

	@Override
	public void setClipboard(String text) {
		GuiScreen.setClipboardString(text == null ? "" : text);
	}

	@Override
	public boolean keyAttackDown() {
		return com.rustyclient.platform.Compat.isMcKeyDown(Minecraft.getMinecraft().gameSettings.keyBindAttack.getKeyCode());
	}

	@Override
	public boolean keyUseDown() {
		return com.rustyclient.platform.Compat.isMcKeyDown(Minecraft.getMinecraft().gameSettings.keyBindUseItem.getKeyCode());
	}

	@Override
	public String username() {
		return Minecraft.getMinecraft().getSession().getUsername();
	}

	@Override
	public String uuid() {
		GameProfile profile = Minecraft.getMinecraft().getSession().func_148256_e();
		if (profile != null && profile.getId() != null) {
			return profile.getId().toString();
		}
		return Minecraft.getMinecraft().getSession().getPlayerID();
	}

	@Override
	public boolean inWorld() {
		Minecraft mc = Minecraft.getMinecraft();
		return mc.thePlayer != null && mc.theWorld != null;
	}

	@Override
	public boolean singleplayer() {
		return Minecraft.getMinecraft().isSingleplayer();
	}

	@Override
	public String serverIp() {
		ServerData data = Minecraft.getMinecraft().func_147104_D();
		return data == null ? null : data.serverIP;
	}

	@Override
	public String dimensionId() {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc.theWorld == null) {
			return "minecraft:overworld";
		}
		int id = mc.theWorld.provider.dimensionId;
		if (id == 0) {
			return "minecraft:overworld";
		}
		if (id == -1) {
			return "minecraft:the_nether";
		}
		if (id == 1) {
			return "minecraft:the_end";
		}
		return "minecraft:dim_" + id;
	}

	@Override
	public double[] playerPos() {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc.thePlayer == null || mc.theWorld == null) {
			return null;
		}
		return new double[]{mc.thePlayer.posX, mc.thePlayer.posY - mc.thePlayer.yOffset, mc.thePlayer.posZ};
	}

	@Override
	public boolean playerDead() {
		Minecraft mc = Minecraft.getMinecraft();
		return mc.thePlayer != null && (mc.thePlayer.isDead || mc.thePlayer.getHealth() <= 0f);
	}

	@Override
	public int fps() {
		return ((RustyMinecraftAccess) (Object) Minecraft.getMinecraft()).rusty$fps();
	}

	@Override
	public void overlayMessage(String text) {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc.ingameGUI != null) {
			mc.ingameGUI.func_110326_a(text, false);
		}
	}

	@Override
	public void addChatMessage(String text) {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc.ingameGUI != null) {
			mc.ingameGUI.getChatGUI().printChatMessage(new ChatComponentText(text));
		}
	}

	@Override
	public List<ModStatus> optimizationMods() {
		Map<String, ModContainer> mods = Loader.instance().getIndexedModList();
		return Arrays.asList(
			new ModStatus("OptiFine", "Shaders and optimization", Compat.optifineVersion()),
			mod(mods, "entityculling", "EntityCulling", "Skips hidden entities"),
			mod(mods, "archaicfix", "ArchaicFix", "Faster rendering and fixes"),
			mod(mods, "hodgepodge", "Hodgepodge", "Performance and bug fixes"),
			mod(mods, "bugtorch", "BugTorch", "Entity and lighting tweaks"),
			mod(mods, "unimixins", "UniMixins", "Mixin compatibility layer")
		);
	}

	private static ModStatus mod(Map<String, ModContainer> mods, String id, String name, String desc) {
		ModContainer c = mods.get(id);
		return new ModStatus(name, desc, c == null ? null : c.getDisplayVersion());
	}

	@Override
	public void drawBlurBehind() {
		LegacyPostEffects.drawMenuBlur();
	}

	@Override
	public void drawHudModulesInMenu() {
		RustyClient.drawHudModules(true, true);
	}

	@Override
	public HudModule hudAt(float pixelX, float pixelY) {
		return RustyClient.hudAt(pixelX, pixelY);
	}

	@Override
	public void beginDraw() {
		if (!drawing) {
			GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_SCISSOR_BIT | GL11.GL_LIGHTING_BIT);
			GL11.glMatrixMode(GL11.GL_PROJECTION);
			GL11.glPushMatrix();
			GL11.glLoadIdentity();
			GL11.glOrtho(0.0, windowWidth(), windowHeight(), 0.0, -3000.0, 3000.0);
			GL11.glMatrixMode(GL11.GL_MODELVIEW);
			GL11.glPushMatrix();
			GL11.glLoadIdentity();
			drawing = true;
		}
		GL11.glDisable(GL11.GL_ALPHA_TEST);
		GL11.glDisable(GL11.GL_LIGHTING);
		GL11.glDisable(GL11.GL_DEPTH_TEST);
		GL11.glDisable(GL11.GL_CULL_FACE);
		GL11.glDepthMask(false);
		GL11.glEnable(GL11.GL_BLEND);
		GL14.glBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
		GL11.glEnable(GL11.GL_TEXTURE_2D);
		GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL11.GL_TEXTURE_ENV_MODE, GL11.GL_MODULATE);
		GL11.glColor4f(1f, 1f, 1f, 1f);
	}

	@Override
	public void endDraw() {
		if (!drawing) {
			return;
		}
		drawing = false;
		GL11.glDisable(GL11.GL_SCISSOR_TEST);
		GL11.glMatrixMode(GL11.GL_MODELVIEW);
		GL11.glPopMatrix();
		GL11.glMatrixMode(GL11.GL_PROJECTION);
		GL11.glPopMatrix();
		GL11.glMatrixMode(GL11.GL_MODELVIEW);
		GL11.glPopAttrib();
	}

	@Override
	public void bindTexture(int glId) {
		GL11.glBindTexture(GL11.GL_TEXTURE_2D, glId);
	}

	@Override
	public void unbindTexture() {
		GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
	}

	@Override
	public void disableTexture2D() {
		GL11.glDisable(GL11.GL_TEXTURE_2D);
	}

	@Override
	public void enableTexture2D() {
		GL11.glEnable(GL11.GL_TEXTURE_2D);
	}

	@Override
	public void scissor(int x, int y, int w, int h) {
		GL11.glEnable(GL11.GL_SCISSOR_TEST);
		int sy = Math.max(0, windowHeight() - (y + h));
		GL11.glScissor(x, sy, Math.max(0, w), Math.max(0, h));
	}

	@Override
	public void endScissor() {
		GL11.glDisable(GL11.GL_SCISSOR_TEST);
	}

	@Override
	public int vanillaWidth(String text, boolean bold) {
		if (text == null || text.isEmpty()) {
			return 0;
		}
		return Minecraft.getMinecraft().fontRenderer.getStringWidth((bold ? "\u00a7l" : "") + text);
	}

	@Override
	public void drawVanillaString(String text, float pixelX, float pixelY, float scale, int argb, boolean bold, boolean shadow) {
		if (text == null || text.isEmpty()) {
			return;
		}
		Minecraft mc = Minecraft.getMinecraft();
		GL11.glEnable(GL11.GL_TEXTURE_2D);
		GL11.glEnable(GL11.GL_BLEND);
		GL11.glDisable(GL11.GL_ALPHA_TEST);
		GL11.glPushMatrix();
		GL11.glTranslatef(pixelX, pixelY, 0f);
		GL11.glScalef(scale, scale, 1f);
		mc.fontRenderer.drawString((bold ? "\u00a7l" : "") + text, 0, 0, argb, shadow);
		GL11.glPopMatrix();
	}

	@Override
	public void drawPlayerHead(float pixelX, float pixelY, float pixelSize) {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc.thePlayer == null) {
			return;
		}
		mc.getTextureManager().bindTexture(mc.thePlayer.getLocationSkin());
		int texH = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_HEIGHT);
		float vh = texH == 64 ? 64f : 32f;
		GL11.glEnable(GL11.GL_TEXTURE_2D);
		GL11.glEnable(GL11.GL_BLEND);
		GL11.glColor4f(1f, 1f, 1f, 1f);
		quadUv(pixelX, pixelY, pixelSize, pixelSize, 8f / 64f, 8f / vh, 16f / 64f, 16f / vh);
		quadUv(pixelX, pixelY, pixelSize, pixelSize, 40f / 64f, 8f / vh, 48f / 64f, 16f / vh);
	}

	@Override
	public void drawItem(Object stack, float pixelX, float pixelY, float pixelSize, boolean decorations) {
		if (!(stack instanceof ItemStack)) {
			return;
		}
		Minecraft mc = Minecraft.getMinecraft();
		ItemStack item = (ItemStack) stack;
		float scale = pixelSize / 16f;
		GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_LIGHTING_BIT);
		GL11.glPushMatrix();
		GL11.glTranslatef(pixelX, pixelY, 0f);
		GL11.glScalef(scale, scale, 1f);
		GL11.glEnable(GL11.GL_DEPTH_TEST);
		GL11.glDepthMask(true);
		GL11.glEnable(GL11.GL_ALPHA_TEST);
		GL11.glAlphaFunc(GL11.GL_GREATER, 0.1f);
		RenderHelper.enableGUIStandardItemLighting();
		ITEM_RENDERER.renderItemAndEffectIntoGUI(mc.fontRenderer, mc.getTextureManager(), item, 0, 0);
		if (decorations) {
			ITEM_RENDERER.renderItemOverlayIntoGUI(mc.fontRenderer, mc.getTextureManager(), item, 0, 0);
		}
		RenderHelper.disableStandardItemLighting();
		GL11.glPopMatrix();
		GL11.glPopAttrib();
	}

	@Override
	public void drawResourceTexture(String texture, int texW, int texH, float u, float v, int uw, int vh, float pixelX, float pixelY, float scale, int argb) {
		Minecraft mc = Minecraft.getMinecraft();
		mc.getTextureManager().bindTexture(new ResourceLocation(texture));
		GL11.glEnable(GL11.GL_TEXTURE_2D);
		GL11.glEnable(GL11.GL_BLEND);
		GL11.glDisable(GL11.GL_ALPHA_TEST);
		GL11.glColor4f(((argb >> 16) & 255) / 255f, ((argb >> 8) & 255) / 255f, (argb & 255) / 255f, (argb >>> 24) / 255f);
		quadUv(pixelX, pixelY, uw * scale, vh * scale, u / texW, v / texH, (u + uw) / texW, (v + vh) / texH);
		GL11.glColor4f(1f, 1f, 1f, 1f);
	}

	@Override
	public void drawResourceRegion(String texture, int texW, int texH, float u, float v, float uw, float vh, float pixelX, float pixelY, float pixelW, float pixelH, int argb, boolean rotate90) {
		Minecraft mc = Minecraft.getMinecraft();
		mc.getTextureManager().bindTexture(new ResourceLocation(texture));
		GL11.glEnable(GL11.GL_TEXTURE_2D);
		GL11.glEnable(GL11.GL_BLEND);
		GL11.glDisable(GL11.GL_ALPHA_TEST);
		GL11.glColor4f(((argb >> 16) & 255) / 255f, ((argb >> 8) & 255) / 255f, (argb & 255) / 255f, (argb >>> 24) / 255f);
		if (rotate90) {
			GL11.glPushMatrix();
			GL11.glTranslatef(pixelX, pixelY, 0f);
			GL11.glRotatef(90f, 0f, 0f, 1f);
			GL11.glTranslatef(0f, -pixelH, 0f);
			quadUv(0f, 0f, pixelW, pixelH, u / texW, v / texH, (u + uw) / texW, (v + vh) / texH);
			GL11.glPopMatrix();
		} else {
			quadUv(pixelX, pixelY, pixelW, pixelH, u / texW, v / texH, (u + uw) / texW, (v + vh) / texH);
		}
		GL11.glColor4f(1f, 1f, 1f, 1f);
	}

	@Override
	public void drawTabPlayerHead(Object entry, float pixelX, float pixelY, float pixelSize) {
	}

	@Override
	public void drawParticlesOverlay() {
	}

	private static void quadUv(float x, float y, float w, float h, float u0, float v0, float u1, float v1) {
		GL11.glBegin(GL11.GL_QUADS);
		GL11.glTexCoord2f(u0, v0);
		GL11.glVertex2f(x, y);
		GL11.glTexCoord2f(u0, v1);
		GL11.glVertex2f(x, y + h);
		GL11.glTexCoord2f(u1, v1);
		GL11.glVertex2f(x + w, y + h);
		GL11.glTexCoord2f(u1, v0);
		GL11.glVertex2f(x + w, y);
		GL11.glEnd();
	}
}
