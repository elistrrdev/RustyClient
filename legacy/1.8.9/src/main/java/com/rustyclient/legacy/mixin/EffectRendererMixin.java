package com.rustyclient.legacy.mixin;

import com.rustyclient.module.Performance;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.particle.EffectRenderer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MovingObjectPosition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EffectRenderer.class)
public abstract class EffectRendererMixin {
	@Inject(method = "addBlockDestroyEffects", at = @At("HEAD"), cancellable = true)
	private void rustyclient$hideDestroy(BlockPos pos, IBlockState state, CallbackInfo ci) {
		if (Performance.hideBlockParticles()) {
			ci.cancel();
		}
	}

	@Inject(method = "addBlockHitEffects(Lnet/minecraft/util/BlockPos;Lnet/minecraft/util/EnumFacing;)V", at = @At("HEAD"), cancellable = true)
	private void rustyclient$hideHit(BlockPos pos, EnumFacing side, CallbackInfo ci) {
		if (Performance.hideBlockParticles()) {
			ci.cancel();
		}
	}

	@Inject(method = "addBlockHitEffects(Lnet/minecraft/util/BlockPos;Lnet/minecraft/util/MovingObjectPosition;)V", at = @At("HEAD"), cancellable = true, remap = false)
	private void rustyclient$hideHitTarget(BlockPos pos, MovingObjectPosition target, CallbackInfo ci) {
		if (Performance.hideBlockParticles()) {
			ci.cancel();
		}
	}
}
