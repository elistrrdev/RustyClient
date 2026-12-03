package com.rustyclient.legacy.mixin;

import com.rustyclient.module.visual.Visuals;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(World.class)
public abstract class WorldMixin {
	@Inject(method = "getWorldTime", at = @At("RETURN"), cancellable = true)
	private void rustyclient$time(CallbackInfoReturnable<Long> cir) {
		cir.setReturnValue(Visuals.TimeWeather.overrideTime(cir.getReturnValue()));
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
