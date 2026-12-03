package com.rustyclient.legacy.mixin;

import com.rustyclient.core.Modules;
import com.rustyclient.legacy.LegacyWorldRender;
import com.rustyclient.module.visual.Visuals;
import com.rustyclient.render.Fonts;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RendererLivingEntity.class)
public abstract class RendererLivingEntityMixin extends Render {
	@Unique
	private EntityLivingBase rusty$current;

	@Shadow
	protected abstract boolean func_110813_b(EntityLivingBase entity);

	@Inject(method = "doRender(Lnet/minecraft/entity/EntityLivingBase;DDDFF)V", at = @At("HEAD"))
	private void rustyclient$captureEntity(EntityLivingBase entity, double x, double y, double z, float yaw, float partialTicks, CallbackInfo ci) {
		rusty$current = entity;
	}

	@Redirect(method = "doRender(Lnet/minecraft/entity/EntityLivingBase;DDDFF)V", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glColor4f(FFFF)V", remap = false))
	private void rustyclient$hitColor(float r, float g, float b, float a) {
		Visuals.HitColor hit = Visuals.HitColor.active();
		if (hit != null && g == 0.0f && b == 0.0f && Math.abs(a - 0.4f) < 0.01f) {
			int c = hit.color.argb();
			float hr = ((c >> 16) & 255) / 255f;
			float hg = ((c >> 8) & 255) / 255f;
			float hb = (c & 255) / 255f;
			float ha = hit.intensity.f();
			GL11.glColor4f(hr, hg, hb, ha);
			return;
		}
		GL11.glColor4f(r, g, b, a);
	}

	@Inject(method = "func_110813_b", at = @At("HEAD"), cancellable = true)
	private void rustyclient$ownNametag(EntityLivingBase entity, CallbackInfoReturnable<Boolean> cir) {
		Visuals.Nametags tags = Modules.get(Visuals.Nametags.class);
		Minecraft mc = Minecraft.getMinecraft();
		if (tags != null && tags.enabled() && tags.own.on() && entity == mc.thePlayer && Minecraft.isGuiEnabled() && !entity.isInvisible() && entity.riddenByEntity == null && !mc.gameSettings.showDebugInfo) {
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "passSpecialRender", at = @At("RETURN"))
	private void rustyclient$healthBar(EntityLivingBase entity, double x, double y, double z, CallbackInfo ci) {
		boolean tagged = this.func_110813_b(entity);
		LegacyWorldRender.drawHealthAbove(entity, x, y, z, tagged);
	}

	@Inject(method = "func_96449_a", at = @At("HEAD"), cancellable = true)
	private void rustyclient$customName(EntityLivingBase entity, double x, double y, double z, String text, float scaleFactor, double distSq, CallbackInfo ci) {
		float lift = LegacyWorldRender.nametagLift(entity, true);
		Visuals.Nametags tags = Visuals.Nametags.active();
		if (lift <= 0f && tags == null) {
			return;
		}
		double drawY = (entity.isPlayerSleeping() ? y - 1.5D : y) + lift;
		if (tags == null) {
			this.func_147906_a(entity, text, x, drawY, z, 64);
			ci.cancel();
			return;
		}
		drawStyledTag(entity, LegacyWorldRender.applyNametagText(entity, text), x, drawY, z, tags);
		ci.cancel();
	}

	@Redirect(method = "passSpecialRender", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glColor4f(FFFF)V", remap = false))
	private void rustyclient$sneakTagColor(float r, float g, float b, float a) {
		GL11.glColor4f(r, g, b, a);
	}

	@Redirect(method = "passSpecialRender", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/Tessellator;setColorRGBA_F(FFFF)V"))
	private void rustyclient$sneakBgOpacity(Tessellator t, float r, float g, float b, float a) {
		Visuals.Nametags tags = Visuals.Nametags.active();
		float alpha = tags == null ? a : (tags.background.on() ? tags.opacity.f() : 0f);
		t.setColorRGBA_F(r, g, b, alpha);
	}

	@Redirect(method = "passSpecialRender", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/FontRenderer;drawString(Ljava/lang/String;III)I"))
	private int rustyclient$sneakTagShadow(FontRenderer fr, String s, int x, int y, int color) {
		Visuals.Nametags tags = Visuals.Nametags.active();
		String clean = LegacyWorldRender.applyNametagText(rusty$current, s);
		if (tags != null && tags.shadow.on()) {
			return fr.drawStringWithShadow(clean, -fr.getStringWidth(clean) / 2, y, color);
		}
		return fr.drawString(clean, -fr.getStringWidth(clean) / 2, y, color);
	}

	@Unique
	private void drawStyledTag(EntityLivingBase entity, String text, double x, double y, double z, Visuals.Nametags tags) {
		double dist = entity.getDistanceSqToEntity(this.renderManager.livingPlayer);
		if (dist > 64 * 64) {
			return;
		}
		FontRenderer fr = this.getFontRendererFromRenderManager();
		float size = 0.016666668f * 1.6f * tags.size.f();
		GL11.glPushMatrix();
		GL11.glTranslatef((float) x, (float) y + entity.height + 0.5f, (float) z);
		GL11.glNormal3f(0f, 1f, 0f);
		GL11.glRotatef(-this.renderManager.playerViewY, 0f, 1f, 0f);
		GL11.glRotatef(this.renderManager.playerViewX, 1f, 0f, 0f);
		GL11.glScalef(-size, -size, size);
		GL11.glDisable(GL11.GL_LIGHTING);
		GL11.glDepthMask(false);
		GL11.glDisable(GL11.GL_DEPTH_TEST);
		GL11.glEnable(GL11.GL_BLEND);
		OpenGlHelper.glBlendFunc(770, 771, 1, 0);

		float bgAlpha = tags.background.on() ? tags.opacity.f() : 0f;
		boolean vanilla = tags.vanillaFont();
		Fonts.Style style = tags.weight.is("Medium") ? Fonts.Style.MEDIUM : (tags.weight.is("Bold") ? Fonts.Style.BOLD : Fonts.Style.SEMIBOLD);

		float textW;
		if (vanilla) {
			textW = fr.getStringWidth(text);
		} else {
			textW = LegacyWorldRender.billboardWidth(style, text);
		}
		int half = (int) Math.ceil(textW / 2f);
		if (bgAlpha > 0.005f) {
			Tessellator tess = Tessellator.instance;
			GL11.glDisable(GL11.GL_TEXTURE_2D);
			tess.startDrawingQuads();
			tess.setColorRGBA_F(0f, 0f, 0f, bgAlpha);
			tess.addVertex(-half - 1, -1, 0);
			tess.addVertex(-half - 1, 8, 0);
			tess.addVertex(half + 1, 8, 0);
			tess.addVertex(half + 1, -1, 0);
			tess.draw();
			GL11.glEnable(GL11.GL_TEXTURE_2D);
		}

		GL11.glEnable(GL11.GL_DEPTH_TEST);
		GL11.glDepthMask(true);
		if (vanilla) {
			int tx = -fr.getStringWidth(text) / 2;
			if (tags.shadow.on()) {
				fr.drawStringWithShadow(text, tx, 0, -1);
			} else {
				fr.drawString(text, tx, 0, -1);
			}
		} else {
			GL11.glDisable(GL11.GL_ALPHA_TEST);
			LegacyWorldRender.drawBillboardText(style, text, -textW / 2f, 6.5f, -1, tags.shadow.on());
		}
		GL11.glEnable(GL11.GL_LIGHTING);
		GL11.glDisable(GL11.GL_BLEND);
		GL11.glColor4f(1f, 1f, 1f, 1f);
		GL11.glPopMatrix();
	}
}
