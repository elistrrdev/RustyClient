package com.rustyclient.legacy.mixin;

import com.rustyclient.module.visual.Visuals;
import net.minecraft.world.storage.WorldInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WorldInfo.class)
public abstract class WorldInfoMixin {
	@Shadow
	private long worldTime;

	@Inject(method = "getWorldTime", at = @At("HEAD"), cancellable = true)
	private void rustyclient$time(CallbackInfoReturnable<Long> cir) {
		long v = Visuals.TimeWeather.overrideTime(this.worldTime);
		if (v != this.worldTime) {
			cir.setReturnValue(v);
		}
	}
}
