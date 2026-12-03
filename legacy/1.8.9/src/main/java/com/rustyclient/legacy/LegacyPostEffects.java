package com.rustyclient.legacy;

import com.rustyclient.module.utility.Utilities;
import com.rustyclient.module.visual.Visuals;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.shader.Framebuffer;
import net.minecraft.client.shader.ShaderGroup;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

import java.nio.ByteBuffer;

public final class LegacyPostEffects {
	private static final ResourceLocation BLUR_SHADER = new ResourceLocation("shaders/post/blur.json");
	private static ShaderGroup menuBlurShader;
	private static int blurW;
	private static int blurH;
	private static int motionTex;
	private static int motionW;
	private static int motionH;
	private static boolean motionValid;
	private static boolean worldRendering;

	private LegacyPostEffects() {
	}

	public static void setWorldRendering(boolean rendering) {
		worldRendering = rendering;
	}

	public static void drawMenuBlur() {
		Minecraft mc = Minecraft.getMinecraft();
		if (!OpenGlHelper.shadersSupported || !OpenGlHelper.isFramebufferEnabled() || mc.getFramebuffer() == null) {
			return;
		}
		int radius = Utilities.MenuBlur.blurriness();
		if (radius <= 0) {
			return;
		}
		try {
			if (menuBlurShader == null) {
				menuBlurShader = new ShaderGroup(mc.getTextureManager(), mc.getResourceManager(), mc.getFramebuffer(), BLUR_SHADER);
				blurW = -1;
				blurH = -1;
			}
			if (blurW != mc.displayWidth || blurH != mc.displayHeight) {
				blurW = mc.displayWidth;
				blurH = mc.displayHeight;
				menuBlurShader.createBindFramebuffers(blurW, blurH);
			}
			if ((Object) menuBlurShader instanceof LegacyAccessors.ShaderBlurAccess) {
				((LegacyAccessors.ShaderBlurAccess) (Object) menuBlurShader).rusty$setRadius(Math.max(1f, radius * 2.2f));
			}
			GlStateManager.matrixMode(GL11.GL_TEXTURE);
			GlStateManager.pushMatrix();
			GlStateManager.loadIdentity();
			menuBlurShader.loadShaderGroup(0f);
			GlStateManager.popMatrix();
			GlStateManager.matrixMode(GL11.GL_MODELVIEW);
			mc.getFramebuffer().bindFramebuffer(true);
		} catch (Throwable t) {
			deleteMenuBlur();
		}
	}

	public static void deleteMenuBlur() {
		if (menuBlurShader != null) {
			try {
				menuBlurShader.deleteShaderGroup();
			} catch (Throwable ignored) {
			}
			menuBlurShader = null;
			blurW = 0;
			blurH = 0;
		}
	}

	public static void renderMotionBlur() {
		if (!worldRendering) {
			motionValid = false;
			return;
		}
		int level = Visuals.MotionBlur.level();
		Minecraft mc = Minecraft.getMinecraft();
		if (level <= 0 || mc.thePlayer == null || mc.theWorld == null) {
			motionValid = false;
			return;
		}
		int w = mc.displayWidth;
		int h = mc.displayHeight;
		if (w <= 0 || h <= 0) {
			return;
		}
		if (motionTex == 0 || motionW != w || motionH != h) {
			deleteMotionBlur();
			motionTex = GL11.glGenTextures();
			motionW = w;
			motionH = h;
			GlStateManager.bindTexture(motionTex);
			GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
			GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
			GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, w, h, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, (ByteBuffer) null);
			GlStateManager.bindTexture(0);
			motionValid = false;
		}
		Framebuffer fb = mc.getFramebuffer();
		if (OpenGlHelper.isFramebufferEnabled() && fb != null) {
			fb.bindFramebuffer(true);
		}
		if (motionValid) {
			float blend = Math.max(0.15f, Math.min(0.88f, 0.24f + level * 0.06f));
			GlStateManager.matrixMode(GL11.GL_PROJECTION);
			GlStateManager.pushMatrix();
			GlStateManager.loadIdentity();
			GlStateManager.ortho(0.0, w, h, 0.0, -1.0, 1.0);
			GlStateManager.matrixMode(GL11.GL_MODELVIEW);
			GlStateManager.pushMatrix();
			GlStateManager.loadIdentity();
			GlStateManager.disableDepth();
			GlStateManager.disableAlpha();
			GlStateManager.disableLighting();
			GlStateManager.disableCull();
			GlStateManager.depthMask(false);
			GlStateManager.enableBlend();
			GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
			GlStateManager.enableTexture2D();
			GlStateManager.bindTexture(motionTex);
			GlStateManager.color(1f, 1f, 1f, blend);
			GL11.glBegin(GL11.GL_QUADS);
			GL11.glTexCoord2f(0f, 1f);
			GL11.glVertex2f(0f, 0f);
			GL11.glTexCoord2f(0f, 0f);
			GL11.glVertex2f(0f, h);
			GL11.glTexCoord2f(1f, 0f);
			GL11.glVertex2f(w, h);
			GL11.glTexCoord2f(1f, 1f);
			GL11.glVertex2f(w, 0f);
			GL11.glEnd();
			GlStateManager.color(1f, 1f, 1f, 1f);
			GlStateManager.depthMask(true);
			GlStateManager.enableDepth();
			GlStateManager.enableAlpha();
			GlStateManager.enableCull();
			GlStateManager.popMatrix();
			GlStateManager.matrixMode(GL11.GL_PROJECTION);
			GlStateManager.popMatrix();
			GlStateManager.matrixMode(GL11.GL_MODELVIEW);
		}
		GlStateManager.bindTexture(motionTex);
		GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 0, 0, w, h);
		GlStateManager.bindTexture(0);
		motionValid = true;
	}

	public static void deleteMotionBlur() {
		if (motionTex != 0) {
			GL11.glDeleteTextures(motionTex);
			motionTex = 0;
			motionW = 0;
			motionH = 0;
			motionValid = false;
		}
	}
}
