package com.rustyclient.legacy.mixin;

import com.rustyclient.core.Modules;
import com.rustyclient.core.RustyUsers;
import com.rustyclient.legacy.LegacyWorldRender;
import com.rustyclient.module.visual.Visuals;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.EntityLivingBase;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.nio.FloatBuffer;

@Mixin(RendererLivingEntity.class)
public abstract class RendererLivingEntityMixin<T extends EntityLivingBase> extends Render<T> {
	@Shadow
	protected FloatBuffer brightnessBuffer;

	@Unique
	private T rusty$current;

	protected RendererLivingEntityMixin(RenderManager renderManager) {
		super(renderManager);
	}

	@Shadow
	protected abstract boolean canRenderName(T entity);

	@Inject(method = "setBrightness", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glTexEnv(IILjava/nio/FloatBuffer;)V", remap = false))
	private void rustyclient$hitColor(T entity, float partialTicks, boolean combineTextures, CallbackInfoReturnable<Boolean> cir) {
		Visuals.HitColor hit = Visuals.HitColor.active();
		if (hit != null && entity != null && (entity.hurtTime > 0 || entity.deathTime > 0)) {
			int c = hit.color.argb();
			float hr = ((c >> 16) & 255) / 255f;
			float hg = ((c >> 8) & 255) / 255f;
			float hb = (c & 255) / 255f;
			float ha = hit.intensity.f();
			brightnessBuffer.position(0);
			brightnessBuffer.put(hr);
			brightnessBuffer.put(hg);
			brightnessBuffer.put(hb);
			brightnessBuffer.put(ha);
			brightnessBuffer.flip();
		}
	}

	@Inject(method = "canRenderName(Lnet/minecraft/entity/EntityLivingBase;)Z", at = @At("HEAD"), cancellable = true)
	private void rustyclient$ownNametag(T entity, CallbackInfoReturnable<Boolean> cir) {
		Visuals.Nametags tags = Modules.get(Visuals.Nametags.class);
		Minecraft mc = Minecraft.getMinecraft();
		if (tags != null && tags.enabled() && tags.own.on() && entity == mc.thePlayer && Minecraft.isGuiEnabled() && !entity.isInvisible() && entity.riddenByEntity == null && !mc.gameSettings.showDebugInfo) {
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "renderName(Lnet/minecraft/entity/EntityLivingBase;DDD)V", at = @At("HEAD"))
	private void rustyclient$captureTagEntity(T entity, double x, double y, double z, CallbackInfo ci) {
		rusty$current = entity;
	}

	@Inject(method = "renderName(Lnet/minecraft/entity/EntityLivingBase;DDD)V", at = @At("RETURN"))
	private void rustyclient$healthBar(T entity, double x, double y, double z, CallbackInfo ci) {
		boolean tagged = this.canRenderName(entity);
		LegacyWorldRender.drawHealthAbove(entity, x, y, z, tagged);
	}

	@Redirect(method = "renderName(Lnet/minecraft/entity/EntityLivingBase;DDD)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/WorldRenderer;color(FFFF)Lnet/minecraft/client/renderer/WorldRenderer;"))
	private WorldRenderer rustyclient$sneakBgOpacity(WorldRenderer wr, float r, float g, float b, float a) {
		Visuals.Nametags tags = Visuals.Nametags.active();
		float alpha = tags == null ? a : (tags.background.on() ? tags.opacity.f() : 0f);
		return wr.color(r, g, b, alpha);
	}

	@Redirect(method = "renderName(Lnet/minecraft/entity/EntityLivingBase;DDD)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/FontRenderer;drawString(Ljava/lang/String;III)I"))
	private int rustyclient$sneakTagText(FontRenderer fr, String s, int x, int y, int color) {
		String clean = LegacyWorldRender.applyNametagText(rusty$current, s);
		Visuals.Nametags tags = Visuals.Nametags.active();
		if (tags != null && tags.shadow.on()) {
			return fr.drawStringWithShadow(clean, -fr.getStringWidth(clean) / 2f, y, color);
		}
		return fr.drawString(clean, -fr.getStringWidth(clean) / 2, y, color);
	}

	@ModifyArg(method = "renderName(Lnet/minecraft/entity/EntityLivingBase;DDD)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/RendererLivingEntity;renderOffsetLivingLabel(Lnet/minecraft/entity/Entity;DDDLjava/lang/String;FD)V"), index = 2)
	private double rustyclient$liftNormalTag(double y) {
		return y + LegacyWorldRender.nametagLift(rusty$current, true);
	}

	@Redirect(method = "renderName(Lnet/minecraft/entity/EntityLivingBase;DDD)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/RendererLivingEntity;renderOffsetLivingLabel(Lnet/minecraft/entity/Entity;DDDLjava/lang/String;FD)V"))
	private void rustyclient$customNormalTag(RendererLivingEntity<T> self, net.minecraft.entity.Entity entity, double x, double y, double z, String text, float p_177069_9_, double p_177069_10_) {
		if (!(entity instanceof EntityLivingBase)) {
			this.renderOffsetLivingLabel((T) entity, x, y, z, text, p_177069_9_, p_177069_10_);
			return;
		}
		EntityLivingBase living = (EntityLivingBase) entity;
		Visuals.Nametags tags = Visuals.Nametags.active();
		boolean hasBadge = RustyUsers.nametagIcon() && LegacyWorldRender.isRustyNametag(living);
		if (tags == null && !hasBadge) {
			this.renderOffsetLivingLabel((T) entity, x, y, z, LegacyWorldRender.applyNametagText(entity, text), p_177069_9_, p_177069_10_);
			return;
		}
		drawStyledTag(living, LegacyWorldRender.applyNametagText(entity, text), x, y, z, tags, hasBadge);
	}

	@Unique
	private void drawStyledTag(EntityLivingBase entity, String text, double x, double y, double z, Visuals.Nametags tags, boolean hasBadge) {
		double dist = entity.getDistanceSqToEntity(this.renderManager.livingPlayer);
		if (dist > 64 * 64) {
			return;
		}
		FontRenderer fr = this.getFontRendererFromRenderManager();
		float tagScale = tags != null ? tags.size.f() : 1f;
		float size = 0.016666668f * 1.6f * tagScale;
		boolean bgOn = tags == null || tags.background.on();
		float bgAlpha = bgOn ? (tags != null ? tags.opacity.f() : 0.25f) : 0f;
		boolean vanilla = tags == null || tags.vanillaFont();
		boolean shadow = tags != null && tags.shadow.on();
		com.rustyclient.render.Fonts.Style style = (tags != null && tags.weight.is("Medium")) ? com.rustyclient.render.Fonts.Style.MEDIUM
			: ((tags != null && tags.weight.is("Bold")) ? com.rustyclient.render.Fonts.Style.BOLD : com.rustyclient.render.Fonts.Style.SEMIBOLD);

		float textW = vanilla ? fr.getStringWidth(text) : LegacyWorldRender.billboardWidth(style, text);
		float badgeW = hasBadge ? 10f : 0f;
		float totalW = textW + badgeW;
		float half = totalW / 2f;

		GlStateManager.pushMatrix();
		GlStateManager.translate((float) x, (float) y + entity.height + 0.5f - (entity.isChild() ? entity.height / 2f : 0f), (float) z);
		GL11.glNormal3f(0f, 1f, 0f);
		GlStateManager.rotate(-this.renderManager.playerViewY, 0f, 1f, 0f);
		GlStateManager.rotate(this.renderManager.playerViewX, 1f, 0f, 0f);
		GlStateManager.scale(-size, -size, size);
		GlStateManager.disableLighting();
		GlStateManager.depthMask(false);
		GlStateManager.disableDepth();
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);

		if (bgAlpha > 0.005f) {
			int ix = (int) Math.ceil(half) + 1;
			GlStateManager.disableTexture2D();
			Tessellator tess = Tessellator.getInstance();
			WorldRenderer wr = tess.getWorldRenderer();
			wr.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
			wr.pos(-ix, -1, 0).color(0f, 0f, 0f, bgAlpha).endVertex();
			wr.pos(-ix, 8, 0).color(0f, 0f, 0f, bgAlpha).endVertex();
			wr.pos(ix, 8, 0).color(0f, 0f, 0f, bgAlpha).endVertex();
			wr.pos(ix, -1, 0).color(0f, 0f, 0f, bgAlpha).endVertex();
			tess.draw();
			GlStateManager.enableTexture2D();
		}

		GlStateManager.enableDepth();
		GlStateManager.depthMask(true);
		float startX = -half;
		if (hasBadge) {
			com.rustyclient.render.Tex logo = RustyUsers.logo();
			if (logo != null) {
				GlStateManager.bindTexture(logo.glId);
				GlStateManager.disableAlpha();
				GlStateManager.color(1f, 1f, 1f, 1f);
				GL11.glBegin(GL11.GL_QUADS);
				GL11.glTexCoord2f(0f, 0f); GL11.glVertex3f(startX, -0.5f, 0f);
				GL11.glTexCoord2f(0f, 1f); GL11.glVertex3f(startX, 7.5f, 0f);
				GL11.glTexCoord2f(1f, 1f); GL11.glVertex3f(startX + 8f, 7.5f, 0f);
				GL11.glTexCoord2f(1f, 0f); GL11.glVertex3f(startX + 8f, -0.5f, 0f);
				GL11.glEnd();
			}
			startX += badgeW;
		}
		if (vanilla) {
			if (shadow) {
				fr.drawStringWithShadow(text, startX, 0f, -1);
			} else {
				fr.drawString(text, (int) startX, 0, -1);
			}
		} else {
			GlStateManager.disableAlpha();
			LegacyWorldRender.drawBillboardText(style, text, startX, 6.5f, -1, shadow);
		}
		GlStateManager.enableAlpha();
		GlStateManager.enableLighting();
		GlStateManager.disableBlend();
		GlStateManager.color(1f, 1f, 1f, 1f);
		GlStateManager.popMatrix();
	}
}
