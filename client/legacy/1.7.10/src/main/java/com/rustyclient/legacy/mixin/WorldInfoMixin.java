package com.rustyclient.legacy.mixin;

import com.rustyclient.module.visual.Visuals;
import net.minecraft.world.storage.WorldInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WorldInfo.class)
public abstract class WorldInfoMixin {
	@Inject(method = "getWorldTime", at = @At("RETURN"), cancellable = true)
	private void rustyclient$time(CallbackInfoReturnable<Long> cir) {
		cir.setReturnValue(Visuals.TimeWeather.overrideTime(cir.getReturnValue()));
	}
}
