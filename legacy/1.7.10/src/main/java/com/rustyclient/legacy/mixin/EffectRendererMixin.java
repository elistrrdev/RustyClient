package com.rustyclient.legacy.mixin;

import com.rustyclient.module.Performance;
import net.minecraft.block.Block;
import net.minecraft.client.particle.EffectRenderer;
import net.minecraft.util.MovingObjectPosition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EffectRenderer.class)
public abstract class EffectRendererMixin {
	@Inject(method = "addBlockDestroyEffects", at = @At("HEAD"), cancellable = true)
	private void rustyclient$hideDestroy(int x, int y, int z, Block block, int meta, CallbackInfo ci) {
		if (Performance.hideBlockParticles()) {
			ci.cancel();
		}
	}

	@Inject(method = "addBlockHitEffects(IIII)V", at = @At("HEAD"), cancellable = true)
	private void rustyclient$hideHit(int x, int y, int z, int side, CallbackInfo ci) {
		if (Performance.hideBlockParticles()) {
			ci.cancel();
		}
	}

	@Inject(method = "addBlockHitEffects(IIILnet/minecraft/util/MovingObjectPosition;)V", at = @At("HEAD"), cancellable = true, remap = false)
	private void rustyclient$hideHitTarget(int x, int y, int z, MovingObjectPosition target, CallbackInfo ci) {
		if (Performance.hideBlockParticles()) {
			ci.cancel();
		}
	}
}
