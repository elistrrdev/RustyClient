package com.rustyclient.legacy.mixin;

import com.rustyclient.legacy.LegacyWorldRender;
import com.rustyclient.module.visual.Visuals;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.RenderGlobal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RenderGlobal.class)
public abstract class RenderGlobalMixin {
	@Inject(method = "doSpawnParticle", at = @At("HEAD"), cancellable = true)
	private void rustyclient$filterParticle(String name, double x, double y, double z, double vx, double vy, double vz, CallbackInfoReturnable<EntityFX> cir) {
		if (LegacyWorldRender.hideParticle(name)) {
			cir.setReturnValue(null);
		}
	}

	@Inject(method = "doSpawnParticle", at = @At("RETURN"))
	private void rustyclient$styleParticle(String name, double x, double y, double z, double vx, double vy, double vz, CallbackInfoReturnable<EntityFX> cir) {
		EntityFX fx = cir.getReturnValue();
		Visuals.Particles p = Visuals.Particles.active();
		if (fx == null || p == null || name == null) {
			return;
		}
		boolean isCrit = "crit".equals(name);
		boolean isMagic = "magicCrit".equals(name);
		if (!isCrit && !isMagic) {
			return;
		}
		float sz = p.critSize.f();
		if (Math.abs(sz - 1f) > 0.01f) {
			fx.multipleParticleScaleBy(sz);
		}
		int custom = -1;
		if (isCrit && p.customCrit.on()) {
			custom = p.critColor.argb();
		} else if (isMagic && p.customMagic.on()) {
			custom = p.magicColor.argb();
		}
		if (custom != -1) {
			float mul = p.shading.on() ? (0.7f + 0.3f * Math.max(fx.getRedColorF(), Math.max(fx.getGreenColorF(), fx.getBlueColorF()))) : 1f;
			fx.setRBGColorF(
				(((custom >> 16) & 255) / 255f) * mul,
				(((custom >> 8) & 255) / 255f) * mul,
				((custom & 255) / 255f) * mul
			);
		}
	}
}
