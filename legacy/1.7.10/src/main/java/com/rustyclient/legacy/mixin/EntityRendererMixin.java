package com.rustyclient.legacy.mixin;

import com.rustyclient.core.Modules;
import com.rustyclient.legacy.LegacyPostEffects;
import com.rustyclient.module.visual.Visuals;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {
	@Shadow
	private Minecraft mc;

	@Unique
	private float rusty$hurtScale = 1f;

	@Inject(method = "getFOVModifier", at = @At("RETURN"), cancellable = true)
	private void rustyclient$zoomFov(float partialTicks, boolean useFovSetting, CallbackInfoReturnable<Float> cir) {
		Visuals.Zoom z = Modules.get(Visuals.Zoom.class);
		if (z != null) {
			float div = z.fovDivisor();
			if (div > 1.001f) {
				cir.setReturnValue(cir.getReturnValue() / div);
			}
		}
	}

	@Redirect(method = "updateLightmap", at = @At(value = "FIELD", target = "Lnet/minecraft/client/settings/GameSettings;gammaSetting:F"))
	private float rustyclient$fullbrightGamma(net.minecraft.client.settings.GameSettings gs) {
		float strength = Visuals.Fullbright.strength();
		if (strength <= 0f) {
			return gs.gammaSetting;
		}
		float target = Math.min(1f, strength) * 16f;
		return Math.max(gs.gammaSetting, target);
	}

	@Inject(method = "hurtCameraEffect", at = @At("HEAD"), cancellable = true)
	private void rustyclient$hurtScaleHead(float partialTicks, CallbackInfo ci) {
		float scale = Visuals.ScreenOverlays.hurtScale();
		rusty$hurtScale = scale;
		if (scale <= 0f) {
			ci.cancel();
		}
	}

	@ModifyArg(method = "hurtCameraEffect", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glRotatef(FFFF)V", remap = false), index = 0)
	private float rustyclient$hurtRotateAngle(float angle) {
		return angle * rusty$hurtScale;
	}

	@Redirect(method = "updateCameraAndRender", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/entity/EntityClientPlayerMP;setAngles(FF)V"))
	private void rustyclient$freelookTurn(net.minecraft.client.entity.EntityClientPlayerMP player, float yaw, float pitch) {
		Visuals.Zoom zoom = Modules.get(Visuals.Zoom.class);
		if (zoom != null) {
			double sens = zoom.sensitivityScale();
			yaw = (float) (yaw * sens);
			pitch = (float) (pitch * sens);
		}
		Visuals.Freelook look = Visuals.Freelook.look();
		if (look != null && look.active()) {
			look.turn(yaw, pitch);
			return;
		}
		player.setAngles(yaw, pitch);
	}

	@Redirect(method = "orientCamera", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/EntityLivingBase;rotationYaw:F"))
	private float rustyclient$freelookYaw(EntityLivingBase e) {
		Visuals.Freelook look = Visuals.Freelook.look();
		if (look != null && look.active() && e == mc.renderViewEntity) {
			return look.yaw + (look.mirrored() ? 180f : 0f);
		}
		return e.rotationYaw;
	}

	@Redirect(method = "orientCamera", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/EntityLivingBase;prevRotationYaw:F"))
	private float rustyclient$freelookPrevYaw(EntityLivingBase e) {
		Visuals.Freelook look = Visuals.Freelook.look();
		if (look != null && look.active() && e == mc.renderViewEntity) {
			return look.yaw + (look.mirrored() ? 180f : 0f);
		}
		return e.prevRotationYaw;
	}

	@Redirect(method = "orientCamera", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/EntityLivingBase;rotationPitch:F"))
	private float rustyclient$freelookPitch(EntityLivingBase e) {
		Visuals.Freelook look = Visuals.Freelook.look();
		if (look != null && look.active() && e == mc.renderViewEntity) {
			return look.mirrored() ? -look.pitch : look.pitch;
		}
		return e.rotationPitch;
	}

	@Redirect(method = "orientCamera", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/EntityLivingBase;prevRotationPitch:F"))
	private float rustyclient$freelookPrevPitch(EntityLivingBase e) {
		Visuals.Freelook look = Visuals.Freelook.look();
		if (look != null && look.active() && e == mc.renderViewEntity) {
			return look.mirrored() ? -look.pitch : look.pitch;
		}
		return e.prevRotationPitch;
	}

	@Inject(method = "renderWorld", at = @At("HEAD"))
	private void rustyclient$worldStart(float partialTicks, long finishTimeNano, CallbackInfo ci) {
		LegacyPostEffects.setWorldRendering(true);
	}

	@Inject(method = "renderWorld", at = @At("RETURN"))
	private void rustyclient$worldEnd(float partialTicks, long finishTimeNano, CallbackInfo ci) {
		LegacyPostEffects.renderMotionBlur();
	}

	@Inject(method = "updateCameraAndRender", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiIngame;renderGameOverlay(FZII)V"))
	private void rustyclient$beforeHud(float partialTicks, CallbackInfo ci) {
		if (mc.theWorld == null) {
			LegacyPostEffects.setWorldRendering(false);
		}
	}
}
