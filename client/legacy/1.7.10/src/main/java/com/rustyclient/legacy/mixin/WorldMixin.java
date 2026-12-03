package com.rustyclient.legacy.mixin;

import com.rustyclient.module.visual.Visuals;
import net.minecraft.world.World;
import net.minecraft.world.storage.WorldInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(World.class)
public abstract class WorldMixin {
	@Shadow
	protected WorldInfo worldInfo;

	@Inject(method = "getWorldTime", at = @At("HEAD"), cancellable = true)
	private void rustyclient$time(CallbackInfoReturnable<Long> cir) {
		if (this.worldInfo != null) {
			long base = this.worldInfo.getWorldTime();
			long v = Visuals.TimeWeather.overrideTime(base);
			if (v != base) {
				cir.setReturnValue(v);
			}
		}
	}

	@Inject(method = "getRainStrength", at = @At("RETURN"), cancellable = true)
	private void rustyclient$rain(float delta, CallbackInfoReturnable<Float> cir) {
		cir.setReturnValue(Visuals.TimeWeather.rain(cir.getReturnValue()));
	}

	@Inject(method = "getWeightedThunderStrength", at = @At("RETURN"), cancellable = true)
	private void rustyclient$thunder(float delta, CallbackInfoReturnable<Float> cir) {
		cir.setReturnValue(Visuals.TimeWeather.thunder(cir.getReturnValue()));
	}
}
