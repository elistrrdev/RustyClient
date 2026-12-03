package com.rustyclient.legacy;

import com.mojang.authlib.GameProfile;
import com.rustyclient.RustyClient;
import com.rustyclient.core.HudModule;
import com.rustyclient.gui.LegacyScreen;
import com.rustyclient.gui.RustyScreen;
import com.rustyclient.module.Performance;
import com.rustyclient.platform.LegacyBridge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.DisplayMode;
import org.lwjgl.opengl.GL11;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public final class LegacyBridgeImpl implements LegacyBridge {
	private static final Logger LOG = LogManager.getLogger("rustyclient");
	private boolean drawing;

	@Override
	public String gameVersion() {
		return "1.8.9";
	}

	@Override
	public String clientVersion() {
		ModContainer mod = Loader.instance().getIndexedModList().get("rustyclient");
		return mod != null ? mod.getDisplayVersion() : "1.0.5";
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
		int s = new ScaledResolution(Minecraft.getMinecraft()).getScaleFactor();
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
	public boolean debugOpen() {
		return Minecraft.getMinecraft().gameSettings.showDebugInfo;
	}

	@Override
	public void refreshFullscreen() {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc == null || !Display.isCreated() || !mc.isFullScreen()) {
			return;
		}
		try {
			DisplayMode dm = Display.getDesktopDisplayMode();
			boolean borderless = Performance.borderlessFullscreen();
			System.setProperty("org.lwjgl.opengl.Window.undecorated", borderless ? "true" : "false");
			Display.setFullscreen(false);
			Display.setDisplayMode(dm);
			Display.setLocation(0, 0);
			Display.setResizable(!borderless);
			if (!borderless) {
				Display.setFullscreen(true);
			}
			mc.resize(Math.max(1, dm.getWidth()), Math.max(1, dm.getHeight()));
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
		Minecraft mc = Minecraft.getMinecraft();
		if (mc.thePlayer != null) {
			mc.gameSettings.sendSettingsToServer();
		}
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
		GameProfile profile = Minecraft.getMinecraft().getSession().getProfile();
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
		ServerData data = Minecraft.getMinecraft().getCurrentServerData();
		return data == null ? null : data.serverIP;
	}

	@Override
	public String dimensionId() {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc.theWorld == null) {
			return "minecraft:overworld";
		}
		int id = mc.theWorld.provider.getDimensionId();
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
		return new double[]{mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ};
	}

	@Override
	public boolean playerDead() {
		Minecraft mc = Minecraft.getMinecraft();
		return mc.thePlayer != null && (mc.thePlayer.isDead || mc.thePlayer.getHealth() <= 0f);
	}

	@Override
	public int fps() {
		return Minecraft.getDebugFPS();
	}

	@Override
	public void overlayMessage(String text) {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc.ingameGUI != null) {
			mc.ingameGUI.setRecordPlaying(text, false);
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
			mod(mods, "patcher", "PolyPatcher", "Bug fixes and optimization"),
			mod(mods, "entityculling", "EntityCulling", "Skips hidden entities"),
			mod(mods, "phosphor-lighting", "Phosphor", "Faster lighting engine"),
			mod(mods, "ksyxis", "Ksyxis", "Faster world loading")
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
			GlStateManager.matrixMode(GL11.GL_PROJECTION);
			GlStateManager.pushMatrix();
			GlStateManager.loadIdentity();
			GlStateManager.ortho(0.0, windowWidth(), windowHeight(), 0.0, -3000.0, 3000.0);
			GlStateManager.matrixMode(GL11.GL_MODELVIEW);
			GlStateManager.pushMatrix();
			GlStateManager.loadIdentity();
			drawing = true;
		}
		GlStateManager.disableAlpha();
		GlStateManager.disableLighting();
		GlStateManager.disableDepth();
		GlStateManager.depthMask(false);
		GlStateManager.disableCull();
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
		GlStateManager.enableTexture2D();
		GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL11.GL_TEXTURE_ENV_MODE, GL11.GL_MODULATE);
		GlStateManager.color(1f, 1f, 1f, 1f);
	}

	@Override
	public void endDraw() {
		if (!drawing) {
			return;
		}
		drawing = false;
		GL11.glDisable(GL11.GL_SCISSOR_TEST);
		GlStateManager.shadeModel(GL11.GL_FLAT);
		GlStateManager.depthMask(true);
		GlStateManager.enableDepth();
		GlStateManager.enableAlpha();
		GlStateManager.alphaFunc(GL11.GL_GREATER, 0.1f);
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
		GlStateManager.enableTexture2D();
		GlStateManager.color(1f, 1f, 1f, 1f);
		GlStateManager.matrixMode(GL11.GL_MODELVIEW);
		GlStateManager.popMatrix();
		GlStateManager.matrixMode(GL11.GL_PROJECTION);
		GlStateManager.popMatrix();
		GlStateManager.matrixMode(GL11.GL_MODELVIEW);
	}

	@Override
	public void bindTexture(int glId) {
		GlStateManager.bindTexture(glId);
	}

	@Override
	public void unbindTexture() {
		GlStateManager.bindTexture(0);
	}

	@Override
	public void disableTexture2D() {
		GlStateManager.disableTexture2D();
	}

	@Override
	public void enableTexture2D() {
		GlStateManager.enableTexture2D();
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
		return Minecraft.getMinecraft().fontRendererObj.getStringWidth((bold ? "\u00a7l" : "") + text);
	}

	@Override
	public void drawVanillaString(String text, float pixelX, float pixelY, float scale, int argb, boolean bold, boolean shadow) {
		if (text == null || text.isEmpty()) {
			return;
		}
		Minecraft mc = Minecraft.getMinecraft();
		GlStateManager.enableTexture2D();
		GlStateManager.enableBlend();
		GlStateManager.disableAlpha();
		GlStateManager.pushMatrix();
		GlStateManager.translate(pixelX, pixelY, 0f);
		GlStateManager.scale(scale, scale, 1f);
		mc.fontRendererObj.drawString((bold ? "\u00a7l" : "") + text, 0f, 0f, argb, shadow);
		GlStateManager.popMatrix();
	}

	@Override
	public void drawPlayerHead(float pixelX, float pixelY, float pixelSize) {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc.thePlayer == null) {
			return;
		}
		mc.getTextureManager().bindTexture(mc.thePlayer.getLocationSkin());
		GlStateManager.enableTexture2D();
		GlStateManager.enableBlend();
		GlStateManager.disableAlpha();
		GlStateManager.color(1f, 1f, 1f, 1f);
		quadUv(pixelX, pixelY, pixelSize, pixelSize, 8f / 64f, 8f / 64f, 16f / 64f, 16f / 64f);
		quadUv(pixelX, pixelY, pixelSize, pixelSize, 40f / 64f, 8f / 64f, 48f / 64f, 16f / 64f);
	}

	@Override
	public void drawItem(Object stack, float pixelX, float pixelY, float pixelSize, boolean decorations) {
		if (!(stack instanceof ItemStack)) {
			return;
		}
		Minecraft mc = Minecraft.getMinecraft();
		ItemStack item = (ItemStack) stack;
		RenderItem renderer = mc.getRenderItem();
		float scale = pixelSize / 16f;
		GlStateManager.pushMatrix();
		GlStateManager.translate(pixelX, pixelY, 0f);
		GlStateManager.scale(scale, scale, 1f);
		GlStateManager.enableDepth();
		GlStateManager.depthMask(true);
		GlStateManager.enableAlpha();
		GlStateManager.alphaFunc(GL11.GL_GREATER, 0.1f);
		RenderHelper.enableGUIStandardItemLighting();
		renderer.renderItemAndEffectIntoGUI(item, 0, 0);
		if (decorations) {
			renderer.renderItemOverlays(mc.fontRendererObj, item, 0, 0);
		}
		RenderHelper.disableStandardItemLighting();
		GlStateManager.popMatrix();
	}

	@Override
	public void drawResourceTexture(String texture, int texW, int texH, float u, float v, int uw, int vh, float pixelX, float pixelY, float scale, int argb) {
		Minecraft mc = Minecraft.getMinecraft();
		mc.getTextureManager().bindTexture(new ResourceLocation(texture));
		GlStateManager.enableTexture2D();
		GlStateManager.enableBlend();
		GlStateManager.disableAlpha();
		GlStateManager.color(((argb >> 16) & 255) / 255f, ((argb >> 8) & 255) / 255f, (argb & 255) / 255f, (argb >>> 24) / 255f);
		quadUv(pixelX, pixelY, uw * scale, vh * scale, u / texW, v / texH, (u + uw) / texW, (v + vh) / texH);
		GlStateManager.color(1f, 1f, 1f, 1f);
	}

	@Override
	public void drawResourceRegion(String texture, int texW, int texH, float u, float v, float uw, float vh, float pixelX, float pixelY, float pixelW, float pixelH, int argb, boolean rotate90) {
		Minecraft mc = Minecraft.getMinecraft();
		mc.getTextureManager().bindTexture(new ResourceLocation(texture));
		GlStateManager.enableTexture2D();
		GlStateManager.enableBlend();
		GlStateManager.disableAlpha();
		GlStateManager.color(((argb >> 16) & 255) / 255f, ((argb >> 8) & 255) / 255f, (argb & 255) / 255f, (argb >>> 24) / 255f);
		if (rotate90) {
			GlStateManager.pushMatrix();
			GlStateManager.translate(pixelX, pixelY, 0f);
			GlStateManager.rotate(90f, 0f, 0f, 1f);
			GlStateManager.translate(0f, -pixelH, 0f);
			quadUv(0f, 0f, pixelW, pixelH, u / texW, v / texH, (u + uw) / texW, (v + vh) / texH);
			GlStateManager.popMatrix();
		} else {
			quadUv(pixelX, pixelY, pixelW, pixelH, u / texW, v / texH, (u + uw) / texW, (v + vh) / texH);
		}
		GlStateManager.color(1f, 1f, 1f, 1f);
	}

	@Override
	public void drawTabPlayerHead(Object entry, float pixelX, float pixelY, float pixelSize) {
		if (!(entry instanceof NetworkPlayerInfo)) {
			return;
		}
		Minecraft mc = Minecraft.getMinecraft();
		mc.getTextureManager().bindTexture(((NetworkPlayerInfo) entry).getLocationSkin());
		GlStateManager.enableTexture2D();
		GlStateManager.enableBlend();
		GlStateManager.disableAlpha();
		GlStateManager.color(1f, 1f, 1f, 1f);
		quadUv(pixelX, pixelY, pixelSize, pixelSize, 8f / 64f, 8f / 64f, 16f / 64f, 16f / 64f);
		quadUv(pixelX, pixelY, pixelSize, pixelSize, 40f / 64f, 8f / 64f, 48f / 64f, 16f / 64f);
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
